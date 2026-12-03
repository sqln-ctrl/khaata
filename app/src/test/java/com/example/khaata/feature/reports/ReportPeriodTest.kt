package com.example.khaata.feature.reports

import org.junit.Assert.assertEquals
import org.junit.Test

class ReportPeriodTest {
    @Test fun wageWeekCrossesYearAndEndsWednesday() {
        assertEquals(ReportDateRange("2026-12-31", "2027-01-06"), reportPeriodContaining("2027-01-01", ReportPeriod.WEEK))
    }
    @Test fun monthHandlesLeapDay() {
        assertEquals(ReportDateRange("2028-02-01", "2028-02-29"), reportPeriodContaining("2028-02-15", ReportPeriod.MONTH))
    }
    @Test fun dailyPeriodUsesSelectedDate() {
        assertEquals(ReportDateRange("2026-12-03", "2026-12-03"), reportPeriodContaining("2026-12-03", ReportPeriod.DAY))
    }
    @Test(expected = IllegalArgumentException::class) fun rejectsInvalidDate() {
        reportPeriodContaining("2026-02-30", ReportPeriod.MONTH)
    }
}
