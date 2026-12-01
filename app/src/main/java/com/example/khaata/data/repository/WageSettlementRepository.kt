package com.example.khaata.data.repository

import com.example.khaata.core.database.WageSettlementDao
import com.example.khaata.feature.wages.WageCalculator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WageSettlementRepository(private val dao: WageSettlementDao) {
    fun observeSettlements() = dao.observeSettlements()
    fun observeAdvanceAllocations() = dao.observeAdvanceAllocations()
    fun observeAdjustments() = dao.observeAdjustments()
    suspend fun settle(workerId: Long, projectId: Long, date: String) {
        val period = WageCalculator.periodContaining(date)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        dao.settle(workerId, projectId, period.start, period.endExclusive, today)
    }
}
