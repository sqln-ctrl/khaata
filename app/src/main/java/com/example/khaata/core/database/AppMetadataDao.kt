package com.example.khaata.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AppMetadataDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(metadata: AppMetadataEntity)

    @Query("SELECT * FROM app_metadata WHERE id = 1")
    suspend fun get(): AppMetadataEntity?
}
