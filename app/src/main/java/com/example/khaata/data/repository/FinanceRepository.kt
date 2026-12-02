package com.example.khaata.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.khaata.core.database.*
import com.example.khaata.feature.projects.validDate
import com.example.khaata.feature.wages.WageCalculator
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FinanceRepository(private val context: Context, private val dao: FinanceDao) {
    fun observeTransactions() = dao.observeTransactions()
    fun observePhotos() = dao.observePhotos()
    fun observeLaborPostings() = dao.observeLaborPostings()
    fun photoFile(name: String) = File(context.filesDir, "finance_photos/$name")
    fun newCameraUri(): Uri {
        val folder = File(context.cacheDir, "finance_camera")
        check(folder.isDirectory || folder.mkdirs())
        val file = File(folder, "${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.financefiles", file)
    }
    suspend fun save(transaction: FinanceTransactionEntity, newPhotos: List<Uri>, removed: Set<Long>) = withContext(Dispatchers.IO) {
        require(transaction.date.isNotBlank() && validDate(transaction.date))
        val files = mutableListOf<File>()
        var databaseMayReferenceFiles = false
        try {
            newPhotos.forEach { uri ->
                val file = photoFile(UUID.randomUUID().toString())
                check(file.parentFile!!.isDirectory || file.parentFile!!.mkdirs())
                files.add(file)
                requireNotNull(context.contentResolver.openInputStream(uri)).use { input -> file.outputStream().use { input.copyTo(it); it.fd.sync() } }
            }
            databaseMayReferenceFiles = true
            val removedFiles = dao.save(transaction, files.map { it.name }, removed)
            removedFiles.forEach { name ->
                try { if (dao.referencesToPhoto(name) == 0) photoFile(name).delete() } catch (_: Exception) { /* Best-effort cleanup after commit. */ }
            }
        } finally {
            if (!databaseMayReferenceFiles) files.forEach { it.delete() }
        }
    }
    suspend fun postLabor(projectId: Long, workerId: Long, date: String, postedDate: String, expectedMinor: Long) {
        require(postedDate.isNotBlank() && validDate(postedDate))
        val week = WageCalculator.periodContaining(date)
        dao.postLabor(projectId, workerId, week.start, week.endExclusive, postedDate, expectedMinor)
    }
}
