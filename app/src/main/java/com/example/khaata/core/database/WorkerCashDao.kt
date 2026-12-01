package com.example.khaata.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WorkerCashDao {
    @Query("SELECT * FROM worker_cash ORDER BY date DESC, id DESC") abstract fun observeAll(): Flow<List<WorkerCashEntity>>
    @Query("SELECT COUNT(*) FROM worker_assignments WHERE workerId = :workerId AND projectId = :projectId") abstract suspend fun hasAssignment(workerId: Long, projectId: Long): Int
    @Insert protected abstract suspend fun insert(cash: WorkerCashEntity)
    @Transaction open suspend fun record(cash: WorkerCashEntity) {
        require(cash.id == 0L && cash.kind in listOf("Advance", "Wage payment") && cash.amountMinor > 0)
        require(hasAssignment(cash.workerId, cash.projectId) > 0)
        insert(cash)
    }
}
