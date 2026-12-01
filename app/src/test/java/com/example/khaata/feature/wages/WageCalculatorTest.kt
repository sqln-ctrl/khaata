package com.example.khaata.feature.wages

import org.junit.Assert.*
import org.junit.Test

class WageCalculatorTest {
    @Test fun thursdayStartsNewWeekAndWednesdayEndsPreviousWeek() {
        assertEquals(WagePeriod("2026-11-26", "2026-12-03"), WageCalculator.periodContaining("2026-12-02"))
        assertEquals(WagePeriod("2026-12-03", "2026-12-10"), WageCalculator.periodContaining("2026-12-03"))
        assertFalse(WagePeriod("2026-11-26", "2026-12-03").contains("2026-12-03"))
    }
    @Test fun grossUsesEachDayRateAndExactManualHalfDay() {
        val days = List(5) { WageDay("Present", 150000, null) } + WageDay("Half-day", 150000, 70000) + WageDay("Absent", 150000, null)
        assertEquals(WageSummary(5, 1, 1, 820000), WageCalculator.summarize(days))
        assertEquals(350000L, WageCalculator.summarize(listOf(WageDay("Present", 150000, null), WageDay("Present", 200000, null))).grossMinor)
    }
    @Test fun advancesAreAppliedInOrderAndOnlyUpToGross() {
        assertEquals(listOf(AdvancePortion(1, 30000), AdvancePortion(2, 70000)), WageCalculator.allocateAdvances(100000, listOf(AvailableAdvance(1, 30000), AvailableAdvance(2, 90000), AvailableAdvance(3, 5000))))
        assertEquals(emptyList<AdvancePortion>(), WageCalculator.allocateAdvances(0, listOf(AvailableAdvance(1, 10000))))
    }
    @Test(expected = IllegalArgumentException::class) fun rejectsMissingHalfDayAmount() { WageCalculator.summarize(listOf(WageDay("Half-day", 150000, null))) }
    @Test(expected = IllegalArgumentException::class) fun rejectsInvalidDate() { WageCalculator.periodContaining("2026-02-30") }
    @Test(expected = ArithmeticException::class) fun rejectsOverflow() { WageCalculator.summarize(listOf(WageDay("Present", Long.MAX_VALUE, null), WageDay("Present", 1, null))) }
}
