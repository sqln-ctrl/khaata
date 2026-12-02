package com.example.khaata.feature.finance

import org.junit.Assert.assertEquals
import org.junit.Test

class FinanceCalculationsTest {
    @Test fun clientBalanceUsesCurrentContractAndAllPayments() {
        assertEquals(30000000L, calculateClientBalance(50000000L, listOf(12000000L, 8000000L)))
        assertEquals(40000000L, calculateClientBalance(60000000L, listOf(12000000L, 8000000L)))
    }
    @Test(expected = ArithmeticException::class) fun rejectsOverflow() {
        calculateClientBalance(Long.MIN_VALUE, listOf(1))
    }
}
