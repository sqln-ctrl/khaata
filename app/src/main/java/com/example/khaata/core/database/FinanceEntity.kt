package com.example.khaata.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "finance_transactions", foreignKeys = [ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"])], indices = [Index("projectId")])
data class FinanceTransactionEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val projectId: Long, val kind: String, val amountMinor: Long, val date: String, val category: String, val reference: String, val notes: String)

@Entity(tableName = "finance_photos", foreignKeys = [ForeignKey(entity = FinanceTransactionEntity::class, parentColumns = ["id"], childColumns = ["transactionId"], onDelete = ForeignKey.CASCADE)], indices = [Index("transactionId")])
data class FinancePhotoEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val transactionId: Long, val fileName: String)

@Entity(tableName = "labor_postings", foreignKeys = [ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"]), ForeignKey(entity = WorkerEntity::class, parentColumns = ["id"], childColumns = ["workerId"])], indices = [Index("projectId"), Index("workerId"), Index(value = ["projectId", "workerId", "periodStart"])])
data class LaborPostingEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val projectId: Long, val workerId: Long, val periodStart: String, val postedDate: String, val amountMinor: Long)
