package com.example.khaata

import androidx.room.Room
import android.content.Context
import com.example.khaata.data.repository.FinanceRepository
import java.util.UUID
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.khaata.core.database.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FinanceDatabaseTest {
    @Test fun expenseAndClientPaymentsStayWithTheirProjectAndEditsKeepReceipts() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val a = db.projectDao().insert(ProjectEntity(name = "A", contractMinor = 500000))
            val b = db.projectDao().insert(ProjectEntity(name = "B"))
            val dao = db.financeDao()
            dao.save(FinanceTransactionEntity(projectId = a, kind = "Expense", amountMinor = 10000, date = "2026-12-03", category = "Transport", reference = "", notes = "Fuel"), listOf("receipt-a"), emptySet())
            dao.save(FinanceTransactionEntity(projectId = b, kind = "Client payment", amountMinor = 30000, date = "2026-12-02", category = "", reference = "First", notes = ""), listOf("receipt-b"), emptySet())
            val transactions = dao.observeTransactions().first()
            val expense = transactions.single { it.kind == "Expense" }
            dao.save(expense.copy(amountMinor = 12000), emptyList(), emptySet())
            assertEquals(12000L, dao.observeTransactions().first().single { it.id == expense.id }.amountMinor)
            assertEquals("receipt-a", dao.observePhotos().first().single { it.transactionId == expense.id }.fileName)
            try { dao.save(expense.copy(projectId = b), emptyList(), emptySet()); fail("A transaction cannot move to another project") } catch (_: IllegalArgumentException) { }
            assertEquals(a, dao.transaction(expense.id)!!.projectId)
        } finally { db.close() }
    }
    @Test fun laborPostingsAreIdempotentAndCorrectionsAreExplicitDeltas() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val project = db.projectDao().insert(ProjectEntity(name = "Site"))
            db.workerDao().save(WorkerEntity(name = "Ali", phone = "", trade = "", dailyRateMinor = 150000), project, 100)
            val worker = db.workerDao().observeWorkers().first().single()
            db.attendanceDao().save(worker.id, project, "2026-12-03", 100, 200, "Present", null)
            val finance = db.financeDao()
            finance.postLabor(project, worker.id, "2026-12-03", "2026-12-10", "2026-12-04", 150000)
            try { finance.postLabor(project, worker.id, "2026-12-03", "2026-12-10", "2026-12-04", 150000); fail("Duplicate posting must fail") } catch (_: IllegalArgumentException) { }
            db.workerCashDao().record(WorkerCashEntity(workerId = worker.id, projectId = project, date = "2026-12-04", kind = "Wage payment", amountMinor = 50000))
            assertEquals(1, finance.observeLaborPostings().first().size)
            db.attendanceDao().save(worker.id, project, "2026-12-03", 100, 200, "Half-day", 70000)
            try { finance.postLabor(project, worker.id, "2026-12-03", "2026-12-10", "2026-12-05", 150000); fail("Stale confirmation must fail") } catch (_: IllegalArgumentException) { }
            finance.postLabor(project, worker.id, "2026-12-03", "2026-12-10", "2026-12-05", -80000)
            assertEquals(70000L, finance.observeLaborPostings().first().sumOf { it.amountMinor })
        } finally { db.close() }
    }
    @Test fun removingAReceiptKeepsFilesReferencedByOtherTransactions() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KhaataDatabase::class.java).build()
        val repository = FinanceRepository(context, db.financeDao())
        val name = UUID.randomUUID().toString()
        val file = repository.photoFile(name)
        try {
            file.parentFile!!.mkdirs(); file.writeText("receipt")
            val project = db.projectDao().insert(ProjectEntity(name = "Site"))
            val dao = db.financeDao()
            dao.save(FinanceTransactionEntity(projectId = project, kind = "Expense", amountMinor = 100, date = "2026-12-03", category = "Transport", reference = "", notes = "First"), listOf(name), emptySet())
            dao.save(FinanceTransactionEntity(projectId = project, kind = "Expense", amountMinor = 200, date = "2026-12-03", category = "Transport", reference = "", notes = "Second"), listOf(name), emptySet())
            val records = dao.observeTransactions().first()
            val first = records.single { it.notes == "First" }
            val second = records.single { it.notes == "Second" }
            val firstPhoto = dao.photosFor(first.id).single()
            repository.save(first, emptyList(), setOf(firstPhoto.id))
            assertTrue("A receipt still referenced by another transaction must remain", file.exists())
            val secondPhoto = dao.photosFor(second.id).single()
            repository.save(second, emptyList(), setOf(secondPhoto.id))
            assertFalse("An unreferenced receipt can be removed", file.exists())
        } finally { db.close(); file.delete() }
    }

}
