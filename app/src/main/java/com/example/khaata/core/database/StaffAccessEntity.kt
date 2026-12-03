package com.example.khaata.core.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "staff_access")
data class StaffAccessEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val salt: ByteArray, val digest: ByteArray)
data class StaffSummary(val id: Long, val name: String)

@Dao
interface StaffAccessDao {
    @Query("SELECT id, name FROM staff_access ORDER BY name COLLATE NOCASE, id") fun observe(): Flow<List<StaffSummary>>
    @Query("SELECT * FROM staff_access ORDER BY id") suspend fun credentials(): List<StaffAccessEntity>
    @Insert suspend fun insert(staff: StaffAccessEntity)
    @Query("DELETE FROM staff_access WHERE id = :id") suspend fun remove(id: Long)
}
