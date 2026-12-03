package com.example.khaata.data.repository

import android.content.Context
import android.database.Cursor
import android.net.Uri
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.khaata.core.database.KhaataDatabase
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Versioned, checksummed local export. The app PIN is device-specific and is not exported. */
class BackupRepository(private val context: Context, private val database: KhaataDatabase) {
    private val tables = listOf("app_metadata", "projects", "workers", "project_photos", "worker_assignments", "worker_rates", "attendance", "worker_cash", "wage_payment_allocations", "wage_settlements", "advance_allocations", "wage_adjustments", "finance_transactions", "finance_photos", "labor_postings")
    private val photoName = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
    private val photoDir get() = File(context.filesDir, "project_photos")
    private val financePhotoDir get() = File(context.filesDir, "finance_photos")

    suspend fun export(uri: Uri) = withContext(Dispatchers.IO) {
        requireNotNull(context.contentResolver.openOutputStream(uri, "w")) { "Cannot open backup destination" }.use { output ->
            ZipOutputStream(output.buffered()).use { zip ->
                val hashes = JSONObject()
                database.runInTransaction {
                    val sql = database.openHelper.readableDatabase
                    val data = JSONObject().put("format", 1).put("schema", 11)
                    val all = JSONObject()
                    val photos = linkedSetOf<String>()
                    val financePhotos = linkedSetOf<String>()
                    tables.forEach { table ->
                        val rows = JSONArray()
                        sql.query("SELECT * FROM `$table`").use { cursor ->
                            while (cursor.moveToNext()) {
                                val row = JSONObject()
                                for (i in 0 until cursor.columnCount) {
                                    val value: Any = when (cursor.getType(i)) {
                                        Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                                        Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i)
                                        Cursor.FIELD_TYPE_STRING -> cursor.getString(i)
                                        else -> error("Unsupported value in $table")
                                    }
                                    row.put(cursor.getColumnName(i), value)
                                }
                                if (table == "project_photos") photos.add(row.getString("fileName").also { require(photoName.matches(it)) })
                                if (table == "finance_photos") financePhotos.add(row.getString("fileName").also { require(photoName.matches(it)) })
                                rows.put(row)
                            }
                        }
                        all.put(table, rows)
                    }
                    data.put("tables", all)
                    writeEntry(zip, "data.json", data.toString().byteInputStream(), hashes)
                    photos.forEach { name ->
                        val file = File(photoDir, name)
                        require(file.isFile) { "A project photo is missing" }
                        file.inputStream().use { writeEntry(zip, "photos/$name", it, hashes) }
                    }
                    financePhotos.forEach { name ->
                        val file = File(financePhotoDir, name)
                        require(file.isFile) { "A receipt photo is missing" }
                        file.inputStream().use { writeEntry(zip, "finance_photos/$name", it, hashes) }
                    }
                }
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(JSONObject().put("format", 1).put("sha256", hashes).toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
    }

    suspend fun restore(uri: Uri) = withContext(Dispatchers.IO) {
        val staging = File(context.cacheDir, "restore-${UUID.randomUUID()}")
        check(staging.mkdirs())
        val createdPhotos = mutableListOf<File>()
        var databaseMayReferencePhotos = false
        try {
            val actual = mutableMapOf<String, String>()
            var manifest: JSONObject? = null
            requireNotNull(context.contentResolver.openInputStream(uri)) { "Cannot open backup" }.use { source ->
                ZipInputStream(source.buffered()).use { zip ->
                    val names = mutableSetOf<String>()
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        val name = entry.name
                        require(!entry.isDirectory && names.add(name)) { "Invalid or duplicate backup entry" }
                        val allowed = name == "data.json" || name == "manifest.json" || (name.startsWith("photos/") && photoName.matches(name.removePrefix("photos/"))) || (name.startsWith("finance_photos/") && photoName.matches(name.removePrefix("finance_photos/")))
                        require(allowed) { "Unexpected backup entry" }
                        val file = File(staging, name)
                        check(file.parentFile!!.isDirectory || file.parentFile!!.mkdirs())
                        val digest = MessageDigest.getInstance("SHA-256")
                        file.outputStream().buffered().use { target ->
                            val buffer = ByteArray(32768)
                            while (true) { val n = zip.read(buffer); if (n < 0) break; digest.update(buffer, 0, n); target.write(buffer, 0, n) }
                        }
                        if (name == "manifest.json") manifest = JSONObject(file.readText(Charsets.UTF_8)) else actual[name] = digest.digest().hex()
                        zip.closeEntry()
                    }
                }
            }
            val header = requireNotNull(manifest) { "Missing manifest" }
            require(header.getInt("format") == 1) { "Unsupported backup format" }
            val hashes = header.getJSONObject("sha256")
            require(hashes.keys().asSequence().toSet() == actual.keys && actual.containsKey("data.json")) { "Backup is incomplete" }
            actual.forEach { (name, hash) -> require(hashes.getString(name) == hash) { "Backup integrity check failed" } }
            val payload = JSONObject(File(staging, "data.json").readText(Charsets.UTF_8))
            require(payload.getInt("format") == 1 && payload.getInt("schema") in 7..11) { "Incompatible backup version" }
            val rows = payload.getJSONObject("tables")
            if (payload.getInt("schema") == 7) {
                require(rows.keys().asSequence().toSet() == tables.dropLast(3).toSet())
                listOf("finance_transactions", "finance_photos", "labor_postings").forEach { rows.put(it, JSONArray()) }
            }
            if (payload.getInt("schema") < 9) {
                val projects = rows.getJSONArray("projects")
                for (i in 0 until projects.length()) projects.getJSONObject(i).put("progressPercent", 0).put("currentStage", "")
            }
            if (payload.getInt("schema") < 10) {
                val metadata = rows.getJSONArray("app_metadata")
                for (i in 0 until metadata.length()) metadata.getJSONObject(i).put("ownerName", "").put("businessName", "").put("ownerPhone", "")
            }
            require(rows.keys().asSequence().toSet() == tables.toSet()) { "Backup tables are incompatible" }
            val photos = rows.getJSONArray("project_photos")
            val referenced = (0 until photos.length()).map { photos.getJSONObject(it).getString("fileName").also { name -> require(photoName.matches(name)) } }.toSet()
            require(referenced.map { "photos/$it" }.toSet() == actual.keys.filter { it.startsWith("photos/") }.toSet()) { "Project photos are missing or unreferenced" }
            val financeRows = rows.getJSONArray("finance_photos")
            val financeReferenced = (0 until financeRows.length()).map { financeRows.getJSONObject(it).getString("fileName").also { name -> require(photoName.matches(name)) } }.toSet()
            require(financeReferenced.map { "finance_photos/$it" }.toSet() == actual.keys.filter { it.startsWith("finance_photos/") }.toSet()) { "Receipt photos are missing or unreferenced" }

            // Validate all rows, constraints and foreign keys in a separate database first.
            val tempName = "restore-check-${UUID.randomUUID()}.db"
            val checkDb = Room.databaseBuilder(context, KhaataDatabase::class.java, tempName).build()
            try { replaceRows(checkDb, rows) } finally { checkDb.close(); context.deleteDatabase(tempName) }

            check(photoDir.isDirectory || photoDir.mkdirs()) { "Cannot prepare photo storage" }
            val renamed = mutableMapOf<String, String>()
            referenced.forEach { old ->
                val newName = UUID.randomUUID().toString()
                val target = File(photoDir, newName)
                check(!target.exists())
                createdPhotos.add(target)
                File(staging, "photos/$old").inputStream().use { input -> target.outputStream().use { input.copyTo(it); it.fd.sync() } }
                renamed[old] = newName
            }
            for (i in 0 until photos.length()) {
                val row = photos.getJSONObject(i)
                row.put("fileName", requireNotNull(renamed[row.getString("fileName")]))
            }
            if (financeReferenced.isNotEmpty()) check(financePhotoDir.isDirectory || financePhotoDir.mkdirs())
            val renamedFinance = mutableMapOf<String, String>()
            financeReferenced.forEach { old ->
                val newName = UUID.randomUUID().toString()
                val target = File(financePhotoDir, newName)
                check(!target.exists())
                createdPhotos.add(target)
                File(staging, "finance_photos/$old").inputStream().use { input -> target.outputStream().use { input.copyTo(it); it.fd.sync() } }
                renamedFinance[old] = newName
            }
            for (i in 0 until financeRows.length()) {
                val row = financeRows.getJSONObject(i)
                row.put("fileName", requireNotNull(renamedFinance[row.getString("fileName")]))
            }
            // Retain copied files once commit begins: even an error after commit must not
            // leave the restored database pointing at deleted photos.
            databaseMayReferencePhotos = true
            val previousPhotos = replaceRows(database, rows)
            // The database now points only to the new copies. Old referenced files can be
            // removed after commit; a failed cleanup only leaves unused private files.
            previousPhotos.first.filter { photoName.matches(it) && it !in renamed.values }.forEach {
                try { File(photoDir, it).delete() } catch (_: SecurityException) { }
            }
            previousPhotos.second.filter { photoName.matches(it) && it !in renamedFinance.values }.forEach {
                try { File(financePhotoDir, it).delete() } catch (_: SecurityException) { }
            }
        } finally {
            if (!databaseMayReferencePhotos) createdPhotos.forEach {
                try { it.delete() } catch (_: SecurityException) { /* Best effort for uncommitted copies. */ }
            }
            try { staging.deleteRecursively() } catch (_: SecurityException) { /* Best effort for temporary files. */ }
        }
    }

    private fun replaceRows(target: KhaataDatabase, rows: JSONObject): Pair<List<String>, List<String>> {
        val previousPhotos = mutableListOf<String>()
        val previousFinancePhotos = mutableListOf<String>()
        target.runInTransaction {
            val sql = target.openHelper.writableDatabase
            sql.query("SELECT fileName FROM project_photos").use { cursor ->
                while (cursor.moveToNext()) previousPhotos.add(cursor.getString(0))
            }
            sql.query("SELECT fileName FROM finance_photos").use { cursor ->
                while (cursor.moveToNext()) previousFinancePhotos.add(cursor.getString(0))
            }
            tables.asReversed().forEach { sql.execSQL("DELETE FROM `$it`") }
            tables.forEach { table -> insertTable(sql, table, rows.getJSONArray(table)) }
            sql.query("PRAGMA foreign_key_check").use { require(!it.moveToFirst()) { "Invalid linked records" } }
            sql.query("SELECT 1 FROM projects WHERE progressPercent NOT BETWEEN 0 AND 100 OR currentStage NOT IN ('', 'Foundation', 'Structure', 'Finishing') LIMIT 1").use {
                require(!it.moveToFirst()) { "Invalid project progress" }
            }
            verifyLaborRecords(sql)
            sql.query("PRAGMA quick_check").use { require(it.moveToFirst() && it.getString(0) == "ok") { "Invalid database" } }
        }
        return previousPhotos to previousFinancePhotos
    }

    private fun verifyLaborRecords(sql: SupportSQLiteDatabase) {
        // Check the same constraints used by the existing labor write paths.
        val invalid = listOf(
            "SELECT 1 FROM finance_transactions WHERE amountMinor <= 0 OR kind NOT IN ('Expense', 'Client payment') OR (kind = 'Expense' AND TRIM(category) = '') LIMIT 1",
            "SELECT 1 FROM labor_postings WHERE amountMinor = 0 LIMIT 1",
            "SELECT 1 FROM workers WHERE dailyRateMinor < 0 OR archived NOT IN (0, 1) LIMIT 1",
            "SELECT 1 FROM worker_rates WHERE rateMinor < 0 LIMIT 1",
            "SELECT 1 FROM attendance WHERE dailyRateMinor < 0 OR status NOT IN ('Present', 'Absent', 'Half-day') OR (status = 'Half-day' AND (halfDayMinor IS NULL OR halfDayMinor < 0)) OR (status != 'Half-day' AND halfDayMinor IS NOT NULL) LIMIT 1",
            "SELECT 1 FROM worker_cash WHERE amountMinor <= 0 OR kind NOT IN ('Advance', 'Wage payment') LIMIT 1",
            "SELECT 1 FROM wage_payment_allocations a JOIN worker_cash c ON c.id = a.paymentId WHERE a.amountMinor <= 0 OR c.kind != 'Wage payment' LIMIT 1",
            "SELECT 1 FROM wage_payment_allocations a JOIN worker_cash c ON c.id = a.paymentId GROUP BY a.paymentId HAVING SUM(a.amountMinor) > c.amountMinor LIMIT 1",
            "SELECT 1 FROM advance_allocations a JOIN worker_cash c ON c.id = a.advanceId JOIN wage_settlements s ON s.id = a.settlementId WHERE a.amountMinor <= 0 OR c.kind != 'Advance' OR c.workerId != s.workerId OR c.projectId != s.projectId LIMIT 1",
            "SELECT 1 FROM advance_allocations a JOIN worker_cash c ON c.id = a.advanceId GROUP BY a.advanceId HAVING SUM(a.amountMinor) > c.amountMinor LIMIT 1"
        )
        invalid.forEach { query -> sql.query(query).use { require(!it.moveToFirst()) { "Invalid labor records" } } }
    }

    private fun insertTable(sql: SupportSQLiteDatabase, table: String, rows: JSONArray) {
        val columns = mutableListOf<Pair<String, String>>()
        sql.query("PRAGMA table_info(`$table`)").use { c ->
            val name = c.getColumnIndexOrThrow("name"); val type = c.getColumnIndexOrThrow("type")
            while (c.moveToNext()) columns.add(c.getString(name) to c.getString(type))
        }
        val names = columns.map { it.first }.toSet()
        val statement = sql.compileStatement("INSERT INTO `$table` (${columns.joinToString { "`${it.first}`" }}) VALUES (${columns.joinToString { "?" }})")
        try {
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                require(row.keys().asSequence().toSet() == names) { "Incompatible $table record" }
                statement.clearBindings()
                columns.forEachIndexed { index, (name, type) ->
                    val value = row.get(name)
                    when {
                        value === JSONObject.NULL -> statement.bindNull(index + 1)
                        type.equals("INTEGER", true) && (value is Int || value is Long) -> statement.bindLong(index + 1, (value as Number).toLong())
                        type.equals("TEXT", true) && value is String -> statement.bindString(index + 1, value)
                        else -> error("Invalid $table record")
                    }
                }
                statement.executeInsert()
            }
        } finally { statement.close() }
    }

    private fun writeEntry(zip: ZipOutputStream, name: String, input: java.io.InputStream, hashes: JSONObject) {
        val digest = MessageDigest.getInstance("SHA-256")
        zip.putNextEntry(ZipEntry(name))
        val buffer = ByteArray(32768)
        while (true) { val n = input.read(buffer); if (n < 0) break; digest.update(buffer, 0, n); zip.write(buffer, 0, n) }
        zip.closeEntry()
        hashes.put(name, digest.digest().hex())
    }
    private fun ByteArray.hex(): String = joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
