package com.example.khaata.data.repository

import com.example.khaata.core.database.WagePaymentAllocationDao
import com.example.khaata.feature.wages.WageCalculator

class WagePaymentAllocationRepository(private val dao: WagePaymentAllocationDao) {
    fun observeAll() = dao.observeAll()
    suspend fun allocate(paymentId: Long, date: String, amountMinor: Long) {
        val period = WageCalculator.periodContaining(date)
        dao.allocate(paymentId, period.start, amountMinor)
    }
}
