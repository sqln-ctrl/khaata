package com.example.khaata.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "attendance", foreignKeys = [ForeignKey(entity = WorkerEntity::class, parentColumns = ["id"], childColumns = ["workerId"]), ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"])], indices = [Index(value = ["workerId", "projectId", "date"], unique = true), Index("projectId")])
data class AttendanceEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val workerId: Long, val projectId: Long, val date: String, val status: String, val dailyRateMinor: Long, val halfDayMinor: Long?)
