package com.example.khaata.feature.reports

import com.example.khaata.feature.wages.WageCalculator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

internal enum class ReportPeriod { DAY, WEEK, MONTH }
internal data class ReportDateRange(val start: String, val endInclusive: String)

/** Date-only calculations use UTC so a device time-zone change cannot shift the selected dates. */
internal fun reportPeriodContaining(date: String, period: ReportPeriod): ReportDateRange {
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false; timeZone = TimeZone.getTimeZone("UTC") }
    require(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(date))
    val parsed = try { requireNotNull(format.parse(date)) } catch (e: java.text.ParseException) { throw IllegalArgumentException("Invalid date", e) }
    require(format.format(parsed) == date)
    val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply { time = parsed }
    return when (period) {
        ReportPeriod.DAY -> ReportDateRange(date, date)
        ReportPeriod.WEEK -> {
            val wagePeriod = WageCalculator.periodContaining(date)
            calendar.time = requireNotNull(format.parse(wagePeriod.endExclusive))
            calendar.add(Calendar.DAY_OF_MONTH, -1)
            ReportDateRange(wagePeriod.start, format.format(calendar.time))
        }
        ReportPeriod.MONTH -> {
            calendar.set(Calendar.DAY_OF_MONTH, 1)
            val start = format.format(calendar.time)
            calendar.add(Calendar.MONTH, 1)
            calendar.add(Calendar.DAY_OF_MONTH, -1)
            ReportDateRange(start, format.format(calendar.time))
        }
    }
}
