package com.example.khaata.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY name COLLATE NOCASE, id")
    fun observeAll(): Flow<List<ProjectEntity>>
    @Query("SELECT * FROM project_photos WHERE projectId = :projectId ORDER BY id")
    fun observePhotos(projectId: Long): Flow<List<ProjectPhotoEntity>>
    @Insert suspend fun insertPhoto(photo: ProjectPhotoEntity)
    @Insert suspend fun insert(project: ProjectEntity): Long
    @Update suspend fun update(project: ProjectEntity): Int
}
