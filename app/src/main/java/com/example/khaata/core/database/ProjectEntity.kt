package com.example.khaata.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val location: String = "",
    val clientName: String = "",
    val clientContact: String = "",
    val budgetMinor: Long? = null,
    val contractMinor: Long? = null,
    val startDate: String = "",
    val endDate: String = "",
    val description: String = "",
    val notes: String = "",
    val status: String = "Pending",
    @androidx.room.ColumnInfo(defaultValue = "0") val progressPercent: Int = 0,
    @androidx.room.ColumnInfo(defaultValue = "''") val currentStage: String = "",
)

@androidx.room.Entity(tableName = "project_photos", foreignKeys = [androidx.room.ForeignKey(entity = ProjectEntity::class, parentColumns = ["id"], childColumns = ["projectId"], onDelete = androidx.room.ForeignKey.CASCADE)], indices = [androidx.room.Index("projectId")])
data class ProjectPhotoEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val projectId: Long, val fileName: String)
