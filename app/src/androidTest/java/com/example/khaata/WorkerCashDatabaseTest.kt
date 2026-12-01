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
class WorkerCashDatabaseTest {
    @Test fun advancesAndWagePaymentsRemainSeparateDatedEvents() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val project = db.projectDao().insert(ProjectEntity(name = "Site"))
            val other = db.projectDao().insert(ProjectEntity(name = "Other"))
            db.workerDao().save(WorkerEntity(name = "Ali", phone = "", trade = "", dailyRateMinor = 150000), project, 100)
            val worker = db.workerDao().observeWorkers().first().single()
            val dao = db.workerCashDao()
            dao.record(WorkerCashEntity(workerId = worker.id, projectId = project, date = "2026-12-01", kind = "Advance", amountMinor = 200000))
            dao.record(WorkerCashEntity(workerId = worker.id, projectId = project, date = "2026-12-02", kind = "Wage payment", amountMinor = 300000))
            val events = dao.observeAll().first()
            assertEquals(listOf("Wage payment", "Advance"), events.map { it.kind })
            try { dao.record(WorkerCashEntity(workerId = worker.id, projectId = other, date = "2026-12-02", kind = "Advance", amountMinor = 100)); fail("Missing assignment") } catch (_: IllegalArgumentException) { }
            assertEquals(2, dao.observeAll().first().size)
        } finally { db.close() }
    }
}
