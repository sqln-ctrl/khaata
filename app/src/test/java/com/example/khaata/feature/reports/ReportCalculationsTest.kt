package com.example.khaata.feature.reports

import com.example.khaata.core.database.AttendanceEntity
import com.example.khaata.core.database.LaborPostingEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class ReportCalculationsTest {
    @Test fun postingDifferencesAreScopedToProjectAndWorkerWeek() {
        val attendance = listOf(
            AttendanceEntity(workerId = 1, projectId = 1, date = "2026-01-01", status = "Present", dailyRateMinor = 10000, halfDayMinor = null),
            AttendanceEntity(workerId = 2, projectId = 1, date = "2026-01-01", status = "Half-day", dailyRateMinor = 10000, halfDayMinor = 4000),
            AttendanceEntity(workerId = 3, projectId = 2, date = "2026-01-01", status = "Present", dailyRateMinor = 90000, halfDayMinor = null)
        )
        val postings = listOf(
            LaborPostingEntity(projectId = 1, workerId = 1, periodStart = "2026-01-01", postedDate = "2026-01-02", amountMinor = 6000),
            LaborPostingEntity(projectId = 1, workerId = 2, periodStart = "2026-01-01", postedDate = "2026-01-02", amountMinor = 8000),
            LaborPostingEntity(projectId = 2, workerId = 3, periodStart = "2026-01-01", postedDate = "2026-01-02", amountMinor = 90000)
        )
        assertEquals(listOf(-4000L, 4000L), laborPostingDifferences(1, attendance, postings).sorted())
        assertEquals(emptyList<Long>(), laborPostingDifferences(2, attendance, postings))
    }
}
