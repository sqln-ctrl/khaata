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
class AttendanceDatabaseTest {
    @Test fun rosterSaveIsAtomicAndKeepsUntouchedHalfDays() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val project = db.projectDao().insert(ProjectEntity(name = "Site"))
            val workers = db.workerDao()
            listOf("Ali", "Sara", "Khan").forEach { workers.save(WorkerEntity(name = it, phone = "", trade = "", dailyRateMinor = 1000), project, 100) }
            val people = workers.observeWorkers().first().associateBy { it.name }
            val dao = db.attendanceDao()
            dao.save(people.getValue("Khan").id, project, "2026-11-30", 100, 200, "Half-day", 400)
            val changes = listOf(AttendanceChange(people.getValue("Ali").id, "Present", null, null, null), AttendanceChange(people.getValue("Sara").id, "Absent", null, null, null))
            dao.saveRoster(project, "2026-11-30", 100, 200, changes, false)
            val saved = dao.observeAll().first()
            assertEquals(3, saved.size)
            assertEquals(400L, saved.single { it.workerId == people.getValue("Khan").id }.halfDayMinor)
            try {
                dao.saveRoster(project, "2026-11-30", 100, 200, listOf(AttendanceChange(people.getValue("Ali").id, "Absent", saved.single { it.workerId == people.getValue("Ali").id }.id, "Present", null), changes[1]), false)
                fail("Stale roster should fail")
            } catch (_: IllegalStateException) { }
            assertEquals("Present", dao.observeAll().first().single { it.workerId == people.getValue("Ali").id }.status)
        } finally { db.close() }
    }
    @Test fun editsKeepOneEntryAndPreserveRateAndManualHalfDay() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val project = db.projectDao().insert(ProjectEntity(name = "Site"))
            val workers = db.workerDao()
            workers.save(WorkerEntity(name = "Ali", phone = "", trade = "", dailyRateMinor = 150000), project, 100)
            val worker = workers.observeWorkers().first().single()
            val attendance = db.attendanceDao()
            attendance.save(worker.id, project, "2026-11-30", 100, 200, "Present", null)
            workers.save(worker.copy(dailyRateMinor = 200000), project, 210)
            attendance.save(worker.id, project, "2026-11-30", 100, 200, "Half-day", 70000)
            val entry = attendance.observeAll().first().single()
            assertEquals(150000L, entry.dailyRateMinor)
            assertEquals(70000L, entry.halfDayMinor)
            assertEquals("Half-day", entry.status)
            try { attendance.save(worker.id, project, "2026-12-01", 200, 300, "Half-day", null); fail("Half-day amount required") } catch (_: IllegalArgumentException) { }
            workers.save(worker.copy(dailyRateMinor = 200000), null, 300)
            try { attendance.save(worker.id, project, "2026-12-02", 300, 400, "Present", null); fail("Unassigned worker must be rejected") } catch (_: IllegalArgumentException) { }
            assertEquals(1, attendance.observeAll().first().size)
        } finally { db.close() }
    }
}
