package com.example.khaata

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.khaata.core.database.*
import com.example.khaata.data.repository.BackupRepository
import com.example.khaata.data.repository.FinanceRepository
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRestoreTest {
    @Test fun roundTripRestoresRecordsAndPhotos() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KhaataDatabase::class.java).build()
        val photoName = UUID.randomUUID().toString()
        val photo = File(context.filesDir, "project_photos/$photoName")
        val backup = File(context.cacheDir, "test-${UUID.randomUUID()}.zip")
        val receiptSource = File(context.cacheDir, "receipt-${UUID.randomUUID()}.jpg")
        try {
            receiptSource.writeText("receipt bytes")
            photo.parentFile!!.mkdirs(); photo.writeText("photo bytes")
            val project = db.projectDao().insert(ProjectEntity(name = "Original", location = "Site"))
            db.projectDao().insertPhoto(ProjectPhotoEntity(projectId = project, fileName = photoName))
            db.workerDao().save(WorkerEntity(name = "Ali", phone = "123", trade = "Mason", dailyRateMinor = 150000), project, 100)
            val worker = db.workerDao().observeWorkers().first().single()
            db.attendanceDao().save(worker.id, project, "2026-12-03", 100, 200, "Half-day", 70000)
            db.workerCashDao().record(WorkerCashEntity(workerId = worker.id, projectId = project, date = "2026-12-03", kind = "Advance", amountMinor = 20000))
            db.workerCashDao().record(WorkerCashEntity(workerId = worker.id, projectId = project, date = "2026-12-04", kind = "Wage payment", amountMinor = 30000))
            val payment = db.workerCashDao().observeAll().first().single { it.kind == "Wage payment" }
            db.wagePaymentAllocationDao().allocate(payment.id, "2026-12-03", 30000)
            db.wageSettlementDao().settle(worker.id, project, "2026-12-03", "2026-12-10", "2026-12-04")
            db.attendanceDao().saveReviewed(worker.id, project, "2026-12-03", 100, 200, "Present", null, "Half-day", 70000)
            val finance = FinanceRepository(context, db.financeDao())
            finance.save(FinanceTransactionEntity(projectId = project, kind = "Expense", amountMinor = 50000, date = "2026-12-04", category = "Transport", reference = "", notes = "Receipt"), listOf(Uri.fromFile(receiptSource)), emptySet())
            finance.save(FinanceTransactionEntity(projectId = project, kind = "Client payment", amountMinor = 90000, date = "2026-12-04", category = "", reference = "First", notes = ""), emptyList(), emptySet())
            finance.postLabor(project, worker.id, "2026-12-03", "2026-12-04", 150000)
            val repository = BackupRepository(context, db)
            repository.export(Uri.fromFile(backup))
            db.projectDao().update(ProjectEntity(id = project, name = "Changed"))
            repository.restore(Uri.fromFile(backup))
            assertEquals("Original", db.projectDao().observeAll().first().single().name)
            assertEquals("Present", db.attendanceDao().observeAll().first().single().status)
            assertEquals(2, db.workerCashDao().observeAll().first().size)
            assertEquals(30000L, db.wagePaymentAllocationDao().observeAll().first().single().amountMinor)
            assertEquals(20000L, db.wageSettlementDao().observeAdvanceAllocations().first().single().amountMinor)
            assertEquals(80000L, db.wageSettlementDao().observeAdjustments().first().single().deltaMinor)
            assertEquals(2, db.financeDao().observeTransactions().first().size)
            assertEquals(150000L, db.financeDao().observeLaborPostings().first().single().amountMinor)
            val restoredReceipt = db.financeDao().observePhotos().first().single()
            val restoredReceiptFile = finance.photoFile(restoredReceipt.fileName)
            assertEquals("receipt bytes", restoredReceiptFile.readText())
            restoredReceiptFile.delete()
            val restoredPhoto = db.projectDao().observePhotos(project).first().single()
            val restoredFile = File(context.filesDir, "project_photos/${restoredPhoto.fileName}")
            assertEquals("photo bytes", restoredFile.readText())
            assertFalse("Old photo should be removed after a successful restore", photo.exists())
            restoredFile.delete()
            Unit
        } finally { db.close(); photo.delete(); backup.delete(); receiptSource.delete() }
    }

    @Test fun ownerDetailsRestoreWhileStaffCredentialsStayOnDevice() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KhaataDatabase::class.java).build()
        val backup = File(context.cacheDir, "owner-${UUID.randomUUID()}.zip")
        try {
            db.appMetadataDao().insertIfAbsent(AppMetadataEntity(createdAtEpochMillis = 1, ownerName = "Owner", businessName = "Builder", ownerPhone = "123"))
            db.staffAccessDao().insert(StaffAccessEntity(name = "Staff", salt = byteArrayOf(1), digest = byteArrayOf(2)))
            val repository = BackupRepository(context, db)
            repository.export(Uri.fromFile(backup))
            db.appMetadataDao().updateOwner("Changed", "", "")
            db.staffAccessDao().insert(StaffAccessEntity(name = "Added later", salt = byteArrayOf(3), digest = byteArrayOf(4)))
            repository.restore(Uri.fromFile(backup))
            assertEquals("Owner", db.appMetadataDao().get()?.ownerName)
            assertEquals("Builder", db.appMetadataDao().get()?.businessName)
            assertEquals("123", db.appMetadataDao().get()?.ownerPhone)
            assertEquals(2, db.staffAccessDao().observe().first().size)
        } finally { db.close(); backup.delete() }
    }

    @Test fun invalidBackupDoesNotChangeExistingRecords() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KhaataDatabase::class.java).build()
        val bad = File(context.cacheDir, "bad-${UUID.randomUUID()}.zip")
        try {
            db.projectDao().insert(ProjectEntity(name = "Keep me"))
            ZipOutputStream(bad.outputStream()).use { zip -> zip.putNextEntry(ZipEntry("../outside")); zip.write(byteArrayOf(1)); zip.closeEntry() }
            try { BackupRepository(context, db).restore(Uri.fromFile(bad)); fail("Invalid backup must be rejected") } catch (_: Exception) { }
            assertEquals("Keep me", db.projectDao().observeAll().first().single().name)
        } finally { db.close(); bad.delete() }
    }
    @Test fun checksumFailurePreservesExistingRecords() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KhaataDatabase::class.java).build()
        val backup = File(context.cacheDir, "good-${UUID.randomUUID()}.zip")
        val damaged = File(context.cacheDir, "damaged-${UUID.randomUUID()}.zip")
        try {
            db.projectDao().insert(ProjectEntity(name = "Original"))
            val repository = BackupRepository(context, db)
            repository.export(Uri.fromFile(backup))
            java.util.zip.ZipInputStream(backup.inputStream()).use { input ->
                ZipOutputStream(damaged.outputStream()).use { output ->
                    while (true) {
                        val entry = input.nextEntry ?: break
                        val bytes = input.readBytes()
                        output.putNextEntry(ZipEntry(entry.name))
                        output.write(if (entry.name == "data.json") bytes.toString(Charsets.UTF_8).replace("Original", "Damaged!").toByteArray() else bytes)
                        output.closeEntry()
                        input.closeEntry()
                    }
                }
            }
            try { repository.restore(Uri.fromFile(damaged)); fail("Checksum mismatch must fail") } catch (_: IllegalArgumentException) { }
            assertEquals("Original", db.projectDao().observeAll().first().single().name)
        } finally { db.close(); backup.delete(); damaged.delete() }
    }

    @Test fun invalidLaborValuesAreRejectedEvenWithMatchingChecksum() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KhaataDatabase::class.java).build()
        val backup = File(context.cacheDir, "good-${UUID.randomUUID()}.zip")
        val damaged = File(context.cacheDir, "invalid-${UUID.randomUUID()}.zip")
        try {
            val project = db.projectDao().insert(ProjectEntity(name = "Original"))
            db.workerDao().save(WorkerEntity(name = "Ali", phone = "", trade = "", dailyRateMinor = 100000), project, 100)
            val worker = db.workerDao().observeWorkers().first().single()
            db.workerCashDao().record(WorkerCashEntity(workerId = worker.id, projectId = project, date = "2026-12-03", kind = "Advance", amountMinor = 20000))
            val repository = BackupRepository(context, db)
            repository.export(Uri.fromFile(backup))
            val files = linkedMapOf<String, ByteArray>()
            java.util.zip.ZipInputStream(backup.inputStream()).use { input ->
                while (true) { val entry = input.nextEntry ?: break; files[entry.name] = input.readBytes(); input.closeEntry() }
            }
            val data = org.json.JSONObject(files.getValue("data.json").toString(Charsets.UTF_8))
            data.getJSONObject("tables").getJSONArray("worker_cash").getJSONObject(0).put("amountMinor", 0)
            val changed = data.toString().toByteArray(Charsets.UTF_8)
            files["data.json"] = changed
            val hash = java.security.MessageDigest.getInstance("SHA-256").digest(changed).joinToString("") { "%02x".format(it.toInt() and 0xff) }
            val manifest = org.json.JSONObject(files.getValue("manifest.json").toString(Charsets.UTF_8))
            manifest.getJSONObject("sha256").put("data.json", hash)
            files["manifest.json"] = manifest.toString().toByteArray(Charsets.UTF_8)
            ZipOutputStream(damaged.outputStream()).use { output -> files.forEach { (name, bytes) -> output.putNextEntry(ZipEntry(name)); output.write(bytes); output.closeEntry() } }
            try { repository.restore(Uri.fromFile(damaged)); fail("Invalid labor record must fail") } catch (_: IllegalArgumentException) { }
            assertEquals(20000L, db.workerCashDao().observeAll().first().single().amountMinor)
        } finally { db.close(); backup.delete(); damaged.delete() }
    }

    @Test fun versionSevenBackupRestoresWithoutFinanceTables() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KhaataDatabase::class.java).build()
        val current = File(context.cacheDir, "current-${UUID.randomUUID()}.zip")
        val old = File(context.cacheDir, "old-${UUID.randomUUID()}.zip")
        try {
            val id = db.projectDao().insert(ProjectEntity(name = "Old project"))
            val repository = BackupRepository(context, db)
            repository.export(Uri.fromFile(current))
            val files = linkedMapOf<String, ByteArray>()
            java.util.zip.ZipInputStream(current.inputStream()).use { input ->
                while (true) { val entry = input.nextEntry ?: break; files[entry.name] = input.readBytes(); input.closeEntry() }
            }
            val data = org.json.JSONObject(files.getValue("data.json").toString(Charsets.UTF_8))
            data.put("schema", 7)
            val tables = data.getJSONObject("tables")
            listOf("finance_transactions", "finance_photos", "labor_postings").forEach { tables.remove(it) }
            val projects = tables.getJSONArray("projects")
            for (i in 0 until projects.length()) {
                projects.getJSONObject(i).remove("progressPercent")
                projects.getJSONObject(i).remove("currentStage")
            }
            val changed = data.toString().toByteArray(Charsets.UTF_8)
            files["data.json"] = changed
            val hash = java.security.MessageDigest.getInstance("SHA-256").digest(changed).joinToString("") { "%02x".format(it.toInt() and 0xff) }
            val manifest = org.json.JSONObject(files.getValue("manifest.json").toString(Charsets.UTF_8))
            manifest.getJSONObject("sha256").put("data.json", hash)
            files["manifest.json"] = manifest.toString().toByteArray(Charsets.UTF_8)
            ZipOutputStream(old.outputStream()).use { output -> files.forEach { (name, bytes) -> output.putNextEntry(ZipEntry(name)); output.write(bytes); output.closeEntry() } }
            db.projectDao().update(ProjectEntity(id = id, name = "Changed"))
            repository.restore(Uri.fromFile(old))
            assertEquals("Old project", db.projectDao().observeAll().first().single().name)
            assertTrue(db.financeDao().observeTransactions().first().isEmpty())
        } finally { db.close(); current.delete(); old.delete() }
    }

}
