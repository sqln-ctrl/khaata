package com.example.khaata.core.database

import androidx.room.*
import com.example.khaata.feature.wages.WageCalculator
import com.example.khaata.feature.wages.WageDay
import com.example.khaata.feature.wages.AvailableAdvance
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WageSettlementDao {
    @Query("SELECT * FROM wage_settlements ORDER BY periodStart DESC, id DESC") abstract fun observeSettlements(): Flow<List<WageSettlementEntity>>
    @Query("SELECT * FROM advance_allocations ORDER BY id") abstract fun observeAdvanceAllocations(): Flow<List<AdvanceAllocationEntity>>
    @Query("SELECT * FROM wage_adjustments ORDER BY id") abstract fun observeAdjustments(): Flow<List<WageAdjustmentEntity>>
    @Query("SELECT * FROM attendance WHERE workerId = :workerId AND projectId = :projectId AND date >= :start AND date < :end") abstract suspend fun attendance(workerId: Long, projectId: Long, start: String, end: String): List<AttendanceEntity>
    @Query("SELECT * FROM worker_cash WHERE workerId = :workerId AND projectId = :projectId AND kind = 'Advance' AND date <= :settledDate ORDER BY date, id") abstract suspend fun advances(workerId: Long, projectId: Long, settledDate: String): List<WorkerCashEntity>
    @Query("SELECT * FROM advance_allocations WHERE advanceId = :advanceId") abstract suspend fun allocationsForAdvance(advanceId: Long): List<AdvanceAllocationEntity>
    @Insert protected abstract suspend fun insertSettlement(settlement: WageSettlementEntity): Long
    @Insert protected abstract suspend fun insertAdvanceAllocation(allocation: AdvanceAllocationEntity)
    @Transaction open suspend fun settle(workerId: Long, projectId: Long, periodStart: String, periodEnd: String, settledDate: String) {
        val rows = attendance(workerId, projectId, periodStart, periodEnd)
        require(rows.isNotEmpty())
        val gross = WageCalculator.summarize(rows.map { WageDay(it.status, it.dailyRateMinor, it.halfDayMinor) }).grossMinor
        val settlementId = insertSettlement(WageSettlementEntity(workerId = workerId, projectId = projectId, periodStart = periodStart, periodEndExclusive = periodEnd, settledDate = settledDate, grossMinor = gross))
        val available = advances(workerId, projectId, settledDate).map { advance ->
            val allocated = allocationsForAdvance(advance.id).fold(0L) { sum, item -> Math.addExact(sum, item.amountMinor) }
            check(allocated <= advance.amountMinor)
            AvailableAdvance(advance.id, advance.amountMinor - allocated)
        }
        WageCalculator.allocateAdvances(gross, available).forEach { portion ->
            insertAdvanceAllocation(AdvanceAllocationEntity(advanceId = portion.id, settlementId = settlementId, amountMinor = portion.amountMinor))
        }
    }
}
