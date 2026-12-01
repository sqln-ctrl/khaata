package com.example.khaata.core.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
abstract class AttendanceDao {
    @Query("SELECT * FROM attendance ORDER BY date DESC, id DESC") abstract fun observeAll(): Flow<List<AttendanceEntity>>
    @Query("SELECT * FROM attendance WHERE workerId = :workerId AND projectId = :projectId AND date = :date") abstract suspend fun find(workerId: Long, projectId: Long, date: String): AttendanceEntity?
    @Query("SELECT COUNT(*) FROM worker_assignments WHERE workerId = :workerId AND projectId = :projectId AND startedAt < :end AND (endedAt IS NULL OR endedAt > :start)") abstract suspend fun assignedDuring(workerId: Long, projectId: Long, start: Long, end: Long): Int
    @Query("SELECT rateMinor FROM worker_rates WHERE workerId = :workerId AND effectiveAt < :end ORDER BY effectiveAt DESC, id DESC LIMIT 1") abstract suspend fun rateAt(workerId: Long, end: Long): Long?
    @Query("SELECT * FROM wage_settlements WHERE workerId = :workerId AND projectId = :projectId AND periodStart <= :date AND periodEndExclusive > :date LIMIT 1") abstract suspend fun settlementForDate(workerId: Long, projectId: Long, date: String): WageSettlementEntity?
    @Insert abstract suspend fun insertAdjustment(adjustment: WageAdjustmentEntity)
    @Insert abstract suspend fun insert(entry: AttendanceEntity): Long
    @Update abstract suspend fun update(entry: AttendanceEntity): Int
    @Transaction open suspend fun save(workerId: Long, projectId: Long, date: String, start: Long, end: Long, status: String, halfDayMinor: Long?) {
        require(status in listOf("Present", "Absent", "Half-day"))
        require(if (status == "Half-day") halfDayMinor != null && halfDayMinor >= 0 else halfDayMinor == null)
        require(assignedDuring(workerId, projectId, start, end) > 0)
        check(settlementForDate(workerId, projectId, date) == null) { "Settled attendance requires review" }
        val old = find(workerId, projectId, date)
        val rate = old?.dailyRateMinor ?: requireNotNull(rateAt(workerId, end))
        val entry = AttendanceEntity(old?.id ?: 0, workerId, projectId, date, status, rate, halfDayMinor)
        if (old == null) insert(entry) else check(update(entry) == 1)
    }
    @Transaction open suspend fun saveReviewed(workerId: Long, projectId: Long, date: String, start: Long, end: Long, status: String, halfDayMinor: Long?, expectedStatus: String?, expectedHalf: Long?) {
        require(status in listOf("Present", "Absent", "Half-day"))
        require(if (status == "Half-day") halfDayMinor != null && halfDayMinor >= 0 else halfDayMinor == null)
        require(assignedDuring(workerId, projectId, start, end) > 0)
        val settlement = requireNotNull(settlementForDate(workerId, projectId, date))
        val old = find(workerId, projectId, date)
        check(old?.status == expectedStatus && old?.halfDayMinor == expectedHalf)
        val rate = old?.dailyRateMinor ?: requireNotNull(rateAt(workerId, end))
        fun earned(value: String?, half: Long?): Long = when (value) { "Present" -> rate; "Half-day" -> requireNotNull(half); else -> 0L }
        val delta = Math.subtractExact(earned(status, halfDayMinor), earned(old?.status, old?.halfDayMinor))
        val entry = AttendanceEntity(old?.id ?: 0, workerId, projectId, date, status, rate, halfDayMinor)
        if (old == null) insert(entry) else check(update(entry) == 1)
        insertAdjustment(WageAdjustmentEntity(settlementId = settlement.id, date = date, previousStatus = old?.status, previousHalfDayMinor = old?.halfDayMinor, newStatus = status, newHalfDayMinor = halfDayMinor, rateMinor = rate, deltaMinor = delta, reviewedAt = System.currentTimeMillis()))
    }
}
