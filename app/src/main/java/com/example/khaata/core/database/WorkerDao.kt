package com.example.khaata.core.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WorkerDao {
    @Query("SELECT * FROM workers ORDER BY archived, name COLLATE NOCASE, id") abstract fun observeWorkers(): Flow<List<WorkerEntity>>
    @Query("SELECT * FROM worker_assignments ORDER BY startedAt DESC, id DESC") abstract fun observeAssignments(): Flow<List<WorkerAssignmentEntity>>
    @Query("SELECT * FROM workers WHERE id = :id") abstract suspend fun getWorker(id: Long): WorkerEntity?
    @Query("SELECT * FROM worker_assignments WHERE workerId = :workerId AND endedAt IS NULL") abstract suspend fun activeAssignment(workerId: Long): WorkerAssignmentEntity?
    @Insert abstract suspend fun insertWorker(worker: WorkerEntity): Long
    @Update abstract suspend fun updateWorker(worker: WorkerEntity): Int
    @Insert abstract suspend fun insertRate(rate: WorkerRateEntity)
    @Insert abstract suspend fun insertAssignment(assignment: WorkerAssignmentEntity)
    @Query("UPDATE worker_assignments SET endedAt = :now WHERE workerId = :workerId AND endedAt IS NULL") abstract suspend fun endAssignment(workerId: Long, now: Long)
    @Query("SELECT COUNT(*) FROM projects WHERE id = :id AND status != 'Archived'") abstract suspend fun availableProject(id: Long): Int

    @Transaction open suspend fun save(worker: WorkerEntity, projectId: Long?, now: Long) {
        require(worker.name.isNotBlank() && worker.dailyRateMinor >= 0)
        require(!worker.archived || projectId == null)
        val previous = if (worker.id == 0L) null else requireNotNull(getWorker(worker.id))
        val id = if (previous == null) insertWorker(worker) else { check(updateWorker(worker) == 1); worker.id }
        if (previous == null || previous.dailyRateMinor != worker.dailyRateMinor) insertRate(WorkerRateEntity(workerId = id, rateMinor = worker.dailyRateMinor, effectiveAt = now))
        val current = activeAssignment(id)
        if (current?.projectId != projectId) {
            if (projectId != null) require(availableProject(projectId) == 1)
            if (current != null) endAssignment(id, now)
            if (projectId != null) insertAssignment(WorkerAssignmentEntity(workerId = id, projectId = projectId, startedAt = now))
        }
    }
}
