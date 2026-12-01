package com.example.khaata.data.repository

import com.example.khaata.core.database.AttendanceDao
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AttendanceRepository(private val dao: AttendanceDao) {
    fun observeAttendance() = dao.observeAll()
    suspend fun save(workerId: Long, projectId: Long, date: String, status: String, halfDayMinor: Long?, reviewed: Boolean = false, expectedStatus: String? = null, expectedHalf: Long? = null) {
        require(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(date))
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val start = requireNotNull(format.parse(date)).time
        val end = Calendar.getInstance().apply { timeInMillis = start; add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
        if (reviewed) dao.saveReviewed(workerId, projectId, date, start, end, status, halfDayMinor, expectedStatus, expectedHalf)
        else dao.save(workerId, projectId, date, start, end, status, halfDayMinor)
    }
}
