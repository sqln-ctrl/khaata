package com.example.khaata

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.khaata.core.database.KhaataDatabase
import com.example.khaata.core.database.ProjectEntity
import com.example.khaata.core.database.ProjectPhotoEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectDatabaseTest {
    @Test fun removingPhotoPreservesOtherReferences() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val dao = db.projectDao()
            val project = dao.insert(ProjectEntity(name = "Site"))
            dao.insertPhoto(ProjectPhotoEntity(projectId = project, fileName = "shared"))
            dao.insertPhoto(ProjectPhotoEntity(projectId = project, fileName = "shared"))
            val photos = dao.observePhotos(project).first()
            assertEquals("shared" to false, dao.removePhoto(photos[0].id))
            assertEquals(1, dao.observePhotos(project).first().size)
            assertEquals("shared" to true, dao.removePhoto(photos[1].id))
            assertTrue(dao.observePhotos(project).first().isEmpty())
        } finally { db.close() }
    }
    @Test fun deletingProjectRequiresNoLinkedRecordsOrPhotos() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val dao = db.projectDao()
            val empty = dao.insert(ProjectEntity(name = "Empty"))
            val withPhoto = dao.insert(ProjectEntity(name = "With photo"))
            dao.insertPhoto(ProjectPhotoEntity(projectId = withPhoto, fileName = "photo"))
            assertEquals(1, dao.deleteIfUnreferenced(empty))
            assertEquals(0, dao.deleteIfUnreferenced(withPhoto))
            assertEquals(withPhoto, dao.observeAll().first().single().id)
            assertEquals(1, dao.observePhotos(withPhoto).first().size)
        } finally { db.close() }
    }
    @Test fun editingAndArchivingPreservesOtherProjectsAndPhotos() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KhaataDatabase::class.java).build()
        try {
            val dao = db.projectDao()
            val first = dao.insert(ProjectEntity(name = "First"))
            val second = dao.insert(ProjectEntity(name = "Second", contractMinor = 50000))
            dao.insertPhoto(ProjectPhotoEntity(projectId = first, fileName = "first-photo"))
            dao.update(ProjectEntity(id = first, name = "First updated", status = "Archived"))
            val projects = dao.observeAll().first()
            assertEquals("Archived", projects.single { it.id == first }.status)
            assertEquals(50000L, projects.single { it.id == second }.contractMinor ?: -1L)
            assertEquals(1, dao.observePhotos(first).first().size)
            assertTrue(dao.observePhotos(second).first().isEmpty())
        } finally { db.close() }
    }
}
