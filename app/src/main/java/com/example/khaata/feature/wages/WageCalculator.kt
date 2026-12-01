package com.example.khaata.feature.wages

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** Calendar dates are evaluated independently of device time-zone and daylight-saving changes. */
data class WagePeriod(val start: String, val endExclusive: String) {
    fun contains(date: String): Boolean = date >= start && date < endExclusive
}

object WageCalculator {
    private fun formatter() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
        timeZone = TimeZone.getTimeZone("UTC")
    }

    fun periodContaining(date: String): WagePeriod {
        require(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(date))
        val format = formatter()
        val parsed = try { requireNotNull(format.parse(date)) } catch (e: java.text.ParseException) { throw IllegalArgumentException("Invalid date", e) }
        require(format.format(parsed) == date)
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            time = parsed
        }
        val daysSinceThursday = (calendar.get(Calendar.DAY_OF_WEEK) - Calendar.THURSDAY + 7) % 7
        calendar.add(Calendar.DAY_OF_MONTH, -daysSinceThursday)
        val start = format.format(calendar.time)
        calendar.add(Calendar.DAY_OF_MONTH, 7)
        return WagePeriod(start, format.format(calendar.time))
    }

    fun allocateAdvances(grossMinor: Long, available: List<AvailableAdvance>): List<AdvancePortion> {
        require(grossMinor >= 0)
        var remaining = grossMinor
        return available.mapNotNull { advance ->
            require(advance.amountMinor >= 0)
            val amount = minOf(remaining, advance.amountMinor)
            remaining -= amount
            if (amount == 0L) null else AdvancePortion(advance.id, amount)
        }
    }

    fun summarize(entries: List<WageDay>): WageSummary {
        var fullDays = 0
        var halfDays = 0
        var absences = 0
        var gross = 0L
        entries.forEach { day ->
            val earned = when (day.status) {
                "Present" -> { fullDays++; require(day.dailyRateMinor >= 0); day.dailyRateMinor }
                "Half-day" -> { halfDays++; requireNotNull(day.halfDayMinor).also { require(it >= 0) } }
                "Absent" -> { absences++; 0L }
                else -> throw IllegalArgumentException("Unknown attendance status")
            }
            gross = Math.addExact(gross, earned)
        }
        return WageSummary(fullDays, halfDays, absences, gross)
    }
}

data class WageDay(val status: String, val dailyRateMinor: Long, val halfDayMinor: Long?)
data class WageSummary(val fullDays: Int, val halfDays: Int, val absences: Int, val grossMinor: Long)

data class AvailableAdvance(val id: Long, val amountMinor: Long)
data class AdvancePortion(val id: Long, val amountMinor: Long)
