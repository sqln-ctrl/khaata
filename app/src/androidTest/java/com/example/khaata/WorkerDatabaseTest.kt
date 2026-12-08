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
class WorkerDatabaseTest {
    @Test fun deletingWorkerPreservesAssignmentHistory() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val dao = db.workerDao()
            val project = db.projectDao().insert(ProjectEntity(name = "Site"))
            dao.save(WorkerEntity(name = "Unassigned", phone = "", trade = "", dailyRateMinor = 100), null, 1)
            dao.save(WorkerEntity(name = "Assigned", phone = "", trade = "", dailyRateMinor = 100), project, 2)
            val workers = dao.observeWorkers().first()
            val unassigned = workers.single { it.name == "Unassigned" }
            val assigned = workers.single { it.name == "Assigned" }
            assertTrue(dao.deleteIfNoHistory(unassigned.id))
            assertFalse(dao.deleteIfNoHistory(assigned.id))
            assertEquals(assigned.id, dao.observeWorkers().first().single().id)
            assertEquals(1, dao.observeAssignments().first().size)
        } finally { db.close() }
    }
    @Test fun transferAndArchiveRetainAssignmentAndRateHistory() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val first = db.projectDao().insert(ProjectEntity(name = "First"))
            val second = db.projectDao().insert(ProjectEntity(name = "Second"))
            val dao = db.workerDao()
            dao.save(WorkerEntity(name = "Ali", phone = "123", trade = "Mason", dailyRateMinor = 100000), first, 100)
            val worker = dao.observeWorkers().first().single()
            dao.save(worker.copy(dailyRateMinor = 120000), second, 200)
            val history = dao.observeAssignments().first()
            assertEquals(2, history.size)
            assertEquals(200L, history.single { it.projectId == first }.endedAt)
            assertNull(history.single { it.projectId == second }.endedAt)
            val cursor = db.openHelper.readableDatabase.query("SELECT rateMinor FROM worker_rates ORDER BY effectiveAt")
            cursor.use { assertTrue(it.moveToFirst()); assertEquals(100000L, it.getLong(0)); assertTrue(it.moveToNext()); assertEquals(120000L, it.getLong(0)) }
            dao.save(worker.copy(archived = true, dailyRateMinor = 120000), null, 300)
            assertTrue(dao.observeWorkers().first().single().archived)
            assertTrue(dao.observeAssignments().first().all { it.endedAt != null })
        } finally { db.close() }
    }
}
