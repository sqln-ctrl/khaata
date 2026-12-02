package com.example.khaata.core.database

import androidx.room.*
import com.example.khaata.feature.wages.WageCalculator
import com.example.khaata.feature.wages.WageDay
import kotlinx.coroutines.flow.Flow

@Dao
abstract class FinanceDao {
    @Query("SELECT * FROM finance_transactions ORDER BY date DESC, id DESC") abstract fun observeTransactions(): Flow<List<FinanceTransactionEntity>>
    @Query("SELECT * FROM finance_photos ORDER BY id") abstract fun observePhotos(): Flow<List<FinancePhotoEntity>>
    @Query("SELECT * FROM labor_postings ORDER BY postedDate DESC, id DESC") abstract fun observeLaborPostings(): Flow<List<LaborPostingEntity>>
    @Query("SELECT * FROM finance_transactions WHERE id = :id") abstract suspend fun transaction(id: Long): FinanceTransactionEntity?
    @Query("SELECT * FROM finance_photos WHERE transactionId = :id") abstract suspend fun photosFor(id: Long): List<FinancePhotoEntity>
    @Query("SELECT COUNT(*) FROM finance_photos WHERE fileName = :name") abstract suspend fun referencesToPhoto(name: String): Int
    @Insert protected abstract suspend fun insert(transaction: FinanceTransactionEntity): Long
    @Update protected abstract suspend fun update(transaction: FinanceTransactionEntity): Int
    @Insert protected abstract suspend fun insertPhoto(photo: FinancePhotoEntity)
    @Query("DELETE FROM finance_photos WHERE id = :id AND transactionId = :transactionId") protected abstract suspend fun deletePhoto(id: Long, transactionId: Long): Int
    @Query("SELECT * FROM attendance WHERE projectId = :projectId AND workerId = :workerId AND date >= :start AND date < :end") abstract suspend fun attendance(projectId: Long, workerId: Long, start: String, end: String): List<AttendanceEntity>
    @Query("SELECT * FROM labor_postings WHERE projectId = :projectId AND workerId = :workerId AND periodStart = :start ORDER BY id") abstract suspend fun postings(projectId: Long, workerId: Long, start: String): List<LaborPostingEntity>
    @Insert protected abstract suspend fun insertPosting(posting: LaborPostingEntity)

    @Transaction open suspend fun save(transaction: FinanceTransactionEntity, newFiles: List<String>, removed: Set<Long>): List<String> {
        require(transaction.kind in listOf("Expense", "Client payment") && transaction.amountMinor > 0)
        require(transaction.kind != "Expense" || transaction.category.isNotBlank())
        val previous = if (transaction.id == 0L) null else requireNotNull(transaction(transaction.id))
        if (previous != null) require(previous.projectId == transaction.projectId && previous.kind == transaction.kind)
        val id = if (previous == null) insert(transaction) else { check(update(transaction) == 1); transaction.id }
        val existing = photosFor(id)
        require(removed.all { removeId -> existing.any { it.id == removeId } })
        val deleted = existing.filter { it.id in removed }.map { it.fileName }
        removed.forEach { check(deletePhoto(it, id) == 1) }
        newFiles.forEach { insertPhoto(FinancePhotoEntity(transactionId = id, fileName = it)) }
        return deleted
    }

    @Transaction open suspend fun postLabor(projectId: Long, workerId: Long, start: String, end: String, postedDate: String, expectedMinor: Long) {
        val records = attendance(projectId, workerId, start, end)
        require(records.isNotEmpty())
        val earned = WageCalculator.summarize(records.map { WageDay(it.status, it.dailyRateMinor, it.halfDayMinor) }).grossMinor
        val already = postings(projectId, workerId, start).fold(0L) { total, item -> Math.addExact(total, item.amountMinor) }
        val difference = Math.subtractExact(earned, already)
        require(difference != 0L && difference == expectedMinor) { "Labor cost changed; review it again" }
        insertPosting(LaborPostingEntity(projectId = projectId, workerId = workerId, periodStart = start, postedDate = postedDate, amountMinor = difference))
    }
}
