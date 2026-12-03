package com.example.khaata.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** M01 contains application metadata only. Business tables arrive with their milestones. */
@Entity(tableName = "app_metadata")
data class AppMetadataEntity(
    @PrimaryKey val id: Int = 1,
    val createdAtEpochMillis: Long,
    @androidx.room.ColumnInfo(defaultValue = "''") val ownerName: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''") val businessName: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''") val ownerPhone: String = "",
)
