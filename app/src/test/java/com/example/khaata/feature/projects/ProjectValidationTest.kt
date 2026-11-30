package com.example.khaata.feature.projects

import org.junit.Assert.*
import org.junit.Test

class ProjectValidationTest {
    @Test fun amountsUseExactMinorUnits() {
        assertEquals(12345L, parseMoney("123.45") ?: -1L)
        assertEquals(100L, parseMoney("1") ?: -1L)
        assertNull(parseMoney(""))
    }
    @Test fun invalidAmountsAreRejected() {
        listOf("-1", "1.234", "1e3").forEach { value ->
            try { parseMoney(value); fail("Expected rejection for $value") } catch (_: IllegalArgumentException) { }
        }
    }
    @Test fun datesAreStrict() {
        assertTrue(validDate("2024-02-29"))
        assertFalse(validDate("2025-02-29"))
        assertFalse(validDate("2025-2-01"))
    }
}
