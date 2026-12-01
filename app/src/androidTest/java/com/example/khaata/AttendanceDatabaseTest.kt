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
