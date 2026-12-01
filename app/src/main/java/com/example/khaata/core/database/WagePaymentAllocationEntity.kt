package com.example.khaata.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "wage_payment_allocations", foreignKeys = [ForeignKey(entity = WorkerCashEntity::class, parentColumns = ["id"], childColumns = ["paymentId"])], indices = [Index("paymentId"), Index("periodStart")])
data class WagePaymentAllocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paymentId: Long,
    val periodStart: String,
    val amountMinor: Long,
)
