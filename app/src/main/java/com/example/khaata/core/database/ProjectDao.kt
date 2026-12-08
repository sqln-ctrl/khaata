package com.example.khaata.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY name COLLATE NOCASE, id")
    fun observeAll(): Flow<List<ProjectEntity>>
    @Query("SELECT * FROM project_photos WHERE projectId = :projectId ORDER BY id")
    fun observePhotos(projectId: Long): Flow<List<ProjectPhotoEntity>>
    @Insert suspend fun insertPhoto(photo: ProjectPhotoEntity)
    @Query("SELECT * FROM project_photos WHERE id = :id") suspend fun getPhoto(id: Long): ProjectPhotoEntity?
    @Query("DELETE FROM project_photos WHERE id = :id") suspend fun deletePhotoRow(id: Long): Int
    @Query("SELECT COUNT(*) FROM project_photos WHERE fileName = :name") suspend fun photoReferences(name: String): Int
    @Transaction suspend fun removePhoto(id: Long): Pair<String, Boolean> {
        val photo = requireNotNull(getPhoto(id)) { "Photo not found" }
        check(deletePhotoRow(id) == 1)
        return photo.fileName to (photoReferences(photo.fileName) == 0)
    }
    @Insert suspend fun insert(project: ProjectEntity): Long
    @Update suspend fun update(project: ProjectEntity): Int
    @Query("""DELETE FROM projects WHERE id = :id
        AND NOT EXISTS (SELECT 1 FROM project_photos WHERE projectId = :id)
        AND NOT EXISTS (SELECT 1 FROM worker_assignments WHERE projectId = :id)
        AND NOT EXISTS (SELECT 1 FROM attendance WHERE projectId = :id)
        AND NOT EXISTS (SELECT 1 FROM worker_cash WHERE projectId = :id)
        AND NOT EXISTS (SELECT 1 FROM wage_settlements WHERE projectId = :id)
        AND NOT EXISTS (SELECT 1 FROM finance_transactions WHERE projectId = :id)
        AND NOT EXISTS (SELECT 1 FROM labor_postings WHERE projectId = :id)""")
    suspend fun deleteIfUnreferenced(id: Long): Int
}
