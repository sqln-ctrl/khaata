package com.example.khaata.data.repository

import android.content.Context
import android.net.Uri
import com.example.khaata.core.database.ProjectPhotoEntity
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.khaata.core.database.ProjectDao
import com.example.khaata.core.database.ProjectEntity
import kotlinx.coroutines.flow.Flow

interface ProjectRepository {
    fun observeProjects(): Flow<List<ProjectEntity>>
    fun observePhotos(projectId: Long): Flow<List<ProjectPhotoEntity>>
    suspend fun addPhoto(projectId: Long, uri: Uri)
    suspend fun deletePhoto(id: Long): Boolean
    fun photoFile(name: String): File
    suspend fun save(project: ProjectEntity)
    suspend fun deleteIfUnreferenced(id: Long): Boolean
}
class OfflineProjectRepository(private val dao: ProjectDao, private val context: Context) : ProjectRepository {
    override suspend fun deletePhoto(id: Long): Boolean = withContext(Dispatchers.IO) {
        val (name, unreferenced) = dao.removePhoto(id)
        if (!unreferenced) return@withContext true
        // Only app-owned files directly inside the project photo directory may be removed.
        val directory = File(context.filesDir, "project_photos").canonicalFile
        val file = File(directory, name).canonicalFile
        if (file.parentFile != directory) return@withContext false
        !file.exists() || file.delete()
    }
    override suspend fun deleteIfUnreferenced(id: Long) = dao.deleteIfUnreferenced(id) == 1
    override fun observePhotos(projectId: Long) = dao.observePhotos(projectId)
    override fun photoFile(name: String) = File(context.filesDir, "project_photos/$name")
    override suspend fun addPhoto(projectId: Long, uri: Uri) = withContext(Dispatchers.IO) {
        val name = UUID.randomUUID().toString()
        val file = photoFile(name)
        file.parentFile?.mkdirs()
        try {
            context.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Unable to open image" }
                file.outputStream().use { input.copyTo(it) }
            }
            dao.insertPhoto(ProjectPhotoEntity(projectId = projectId, fileName = name))
        } catch (e: Exception) { file.delete(); throw e }
    }
    override fun observeProjects() = dao.observeAll()
    override suspend fun save(project: ProjectEntity) {
        require(project.progressPercent in 0..100 && project.currentStage in listOf("", "Foundation", "Structure", "Finishing"))
        if (project.id == 0L) dao.insert(project) else check(dao.update(project) == 1)
    }
}
