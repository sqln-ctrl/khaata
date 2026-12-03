package com.example.khaata.data.repository

import com.example.khaata.core.database.AppMetadataDao
import com.example.khaata.core.database.AppMetadataEntity

interface FoundationRepository {
    suspend fun initialize()
    fun observeOwner(): kotlinx.coroutines.flow.Flow<AppMetadataEntity?>
    suspend fun updateOwner(name: String, business: String, phone: String)
}

class OfflineFoundationRepository(private val dao: AppMetadataDao) : FoundationRepository {
    override fun observeOwner() = dao.observe()
    override suspend fun updateOwner(name: String, business: String, phone: String) { check(dao.updateOwner(name.trim(), business.trim(), phone.trim()) == 1) }
    override suspend fun initialize() {
        dao.insertIfAbsent(AppMetadataEntity(createdAtEpochMillis = System.currentTimeMillis()))
        checkNotNull(dao.get()) { "Application metadata could not be initialized" }
    }
}
