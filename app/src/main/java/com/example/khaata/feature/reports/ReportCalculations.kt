package com.example.khaata.feature.reports

import com.example.khaata.core.database.AttendanceEntity
import com.example.khaata.core.database.LaborPostingEntity
import com.example.khaata.feature.wages.WageCalculator
import com.example.khaata.feature.wages.WageDay

/** Compare each worker-week independently so corrections cannot conceal unposted work elsewhere. */
internal fun laborPostingDifferences(projectId: Long, attendance: List<AttendanceEntity>, postings: List<LaborPostingEntity>): List<Long> {
    val earned = attendance.filter { it.projectId == projectId }.groupBy { it.workerId to WageCalculator.periodContaining(it.date).start }
    val posted = postings.filter { it.projectId == projectId }.groupBy { it.workerId to it.periodStart }
    return (earned.keys + posted.keys).map { key ->
        val gross = WageCalculator.summarize(earned[key].orEmpty().map { WageDay(it.status, it.dailyRateMinor, it.halfDayMinor) }).grossMinor
        val total = posted[key].orEmpty().fold(0L) { sum, item -> Math.addExact(sum, item.amountMinor) }
        Math.subtractExact(gross, total)
    }.filter { it != 0L }
}
