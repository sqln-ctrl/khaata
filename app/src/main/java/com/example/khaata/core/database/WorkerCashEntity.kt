package com.example.khaata.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Cash paid to a worker. Advance deductions and wage earnings are separate records. */
@Entity(tableName = "worker_cash", foreignKeys = [ForeignKey(entity = WorkerEntity::class, parentColumns = ["id"], childColumns = ["workerId"]), ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"])], indices = [Index("workerId"), Index("projectId")])
data class WorkerCashEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val workerId: Long, val projectId: Long, val date: String, val kind: String, val amountMinor: Long)
