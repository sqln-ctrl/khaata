package com.example.khaata.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "wage_settlements", foreignKeys = [ForeignKey(entity = WorkerEntity::class, parentColumns = ["id"], childColumns = ["workerId"]), ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"])], indices = [Index(value = ["workerId", "projectId", "periodStart"], unique = true), Index("projectId")])
data class WageSettlementEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val workerId: Long, val projectId: Long, val periodStart: String, val periodEndExclusive: String, val settledDate: String, val grossMinor: Long)

@Entity(tableName = "advance_allocations", foreignKeys = [ForeignKey(entity = WorkerCashEntity::class, parentColumns = ["id"], childColumns = ["advanceId"]), ForeignKey(entity = WageSettlementEntity::class, parentColumns = ["id"], childColumns = ["settlementId"])], indices = [Index("advanceId"), Index("settlementId")])
data class AdvanceAllocationEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val advanceId: Long, val settlementId: Long, val amountMinor: Long)

@Entity(tableName = "wage_adjustments", foreignKeys = [ForeignKey(entity = WageSettlementEntity::class, parentColumns = ["id"], childColumns = ["settlementId"])], indices = [Index("settlementId")])
data class WageAdjustmentEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val settlementId: Long, val date: String, val previousStatus: String?, val previousHalfDayMinor: Long?, val newStatus: String, val newHalfDayMinor: Long?, val rateMinor: Long, val deltaMinor: Long, val reviewedAt: Long)
