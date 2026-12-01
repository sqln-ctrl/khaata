package com.example.khaata.core.database

import androidx.room.*

@Entity(tableName = "workers")
data class WorkerEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val phone: String, val trade: String, val dailyRateMinor: Long, val archived: Boolean = false)

@Entity(tableName = "worker_assignments", foreignKeys = [ForeignKey(entity = WorkerEntity::class, parentColumns = ["id"], childColumns = ["workerId"]), ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"])], indices = [Index("workerId"), Index("projectId")])
data class WorkerAssignmentEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val workerId: Long, val projectId: Long, val startedAt: Long, val endedAt: Long? = null)

@Entity(tableName = "worker_rates", foreignKeys = [ForeignKey(entity = WorkerEntity::class, parentColumns = ["id"], childColumns = ["workerId"])], indices = [Index("workerId")])
data class WorkerRateEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val workerId: Long, val rateMinor: Long, val effectiveAt: Long)
