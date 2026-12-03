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
    fun observe(): kotlinx.coroutines.flow.Flow<AppMetadataEntity?>

    @Query("UPDATE app_metadata SET ownerName = :name, businessName = :business, ownerPhone = :phone WHERE id = 1")
    suspend fun updateOwner(name: String, business: String, phone: String): Int

    @Query("SELECT * FROM app_metadata WHERE id = 1")
    suspend fun get(): AppMetadataEntity?
}
