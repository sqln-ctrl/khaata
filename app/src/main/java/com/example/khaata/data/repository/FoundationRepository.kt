package com.example.khaata.data.repository

import com.example.khaata.core.database.AppMetadataDao
import com.example.khaata.core.database.AppMetadataEntity

interface FoundationRepository {
    suspend fun initialize()
}

class OfflineFoundationRepository(private val dao: AppMetadataDao) : FoundationRepository {
    override suspend fun initialize() {
        dao.insertIfAbsent(AppMetadataEntity(createdAtEpochMillis = System.currentTimeMillis()))
        checkNotNull(dao.get()) { "Application metadata could not be initialized" }
    }
}
