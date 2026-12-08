package com.example.khaata.data.repository

import com.example.khaata.core.database.WorkerDao
import com.example.khaata.core.database.WorkerEntity

class WorkerRepository(private val dao: WorkerDao) {
    fun observeWorkers() = dao.observeWorkers()
    fun observeAssignments() = dao.observeAssignments()
    suspend fun save(worker: WorkerEntity, projectId: Long?) = dao.save(worker, projectId, System.currentTimeMillis())
    suspend fun deleteIfNoHistory(id: Long) = dao.deleteIfNoHistory(id)
}
