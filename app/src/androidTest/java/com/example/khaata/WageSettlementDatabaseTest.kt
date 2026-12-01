package com.example.khaata

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.khaata.core.database.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WageSettlementDatabaseTest {
    @Test fun settlementAllocatesAdvancesOnceAndKeepsThemWithProject() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val a = db.projectDao().insert(ProjectEntity(name = "A"))
            val b = db.projectDao().insert(ProjectEntity(name = "B"))
            val workers = db.workerDao()
            workers.save(WorkerEntity(name = "Ali", phone = "", trade = "", dailyRateMinor = 100000), a, 100)
            val worker = workers.observeWorkers().first().single()
            val attendance = db.attendanceDao()
            attendance.save(worker.id, a, "2026-12-03", 100, 200, "Present", null)
            db.workerCashDao().record(WorkerCashEntity(workerId = worker.id, projectId = a, date = "2026-12-03", kind = "Advance", amountMinor = 150000))
            val settlements = db.wageSettlementDao()
            settlements.settle(worker.id, a, "2026-12-03", "2026-12-10", "2026-12-04")
            assertEquals(100000L, settlements.observeAdvanceAllocations().first().single().amountMinor)
            try { attendance.save(worker.id, a, "2026-12-03", 100, 200, "Absent", null); fail("Settled attendance must require review") } catch (_: IllegalStateException) { }
            attendance.saveReviewed(worker.id, a, "2026-12-03", 100, 200, "Absent", null, "Present", null)
            assertEquals(-100000L, settlements.observeAdjustments().first().single().deltaMinor)
            workers.save(worker, b, 200)
            attendance.save(worker.id, b, "2026-12-10", 200, 300, "Present", null)
            settlements.settle(worker.id, b, "2026-12-10", "2026-12-17", "2026-12-11")
            assertEquals(1, settlements.observeAdvanceAllocations().first().size)
            workers.save(worker, a, 300)
            attendance.save(worker.id, a, "2026-12-17", 300, 400, "Present", null)
            settlements.settle(worker.id, a, "2026-12-17", "2026-12-24", "2026-12-18")
            assertEquals(150000L, settlements.observeAdvanceAllocations().first().sumOf { it.amountMinor })
        } finally { db.close() }
    }
    @Test fun paymentCannotBeAllocatedMoreThanOnce() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val p = db.projectDao().insert(ProjectEntity(name = "Site"))
            db.workerDao().save(WorkerEntity(name = "Ali", phone = "", trade = "", dailyRateMinor = 100000), p, 100)
            val w = db.workerDao().observeWorkers().first().single()
            db.workerCashDao().record(WorkerCashEntity(workerId = w.id, projectId = p, date = "2026-12-01", kind = "Wage payment", amountMinor = 300000))
            val payment = db.workerCashDao().observeAll().first().single()
            val dao = db.wagePaymentAllocationDao()
            dao.allocate(payment.id, "2026-11-26", 200000)
            try { dao.allocate(payment.id, "2026-12-03", 100001); fail("Over-allocation must fail") } catch (_: IllegalArgumentException) { }
            dao.allocate(payment.id, "2026-12-03", 100000)
            assertEquals(300000L, dao.observeAll().first().sumOf { it.amountMinor })
        } finally { db.close() }
    }
}
