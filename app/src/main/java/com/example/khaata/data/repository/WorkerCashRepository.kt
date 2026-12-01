package com.example.khaata.data.repository

import com.example.khaata.core.database.WorkerCashDao
import com.example.khaata.core.database.WorkerCashEntity
import com.example.khaata.feature.projects.validDate

class WorkerCashRepository(private val dao: WorkerCashDao) {
    fun observeAll() = dao.observeAll()
    suspend fun record(cash: WorkerCashEntity) {
        require(cash.date.isNotBlank() && validDate(cash.date))
        dao.record(cash)
    }
}
