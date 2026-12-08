package com.example.khaata.feature.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.core.database.ProjectEntity
import com.example.khaata.data.repository.ProjectRepository
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProjectViewModel(private val repository: ProjectRepository) : ViewModel() {
    val error = MutableStateFlow<String?>(null)
    val projects = repository.observeProjects().catch { error.value = "Could not load projects." }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val saving = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)

    fun deletePhoto(id: Long, done: () -> Unit) {
        if (saving.value) return
        saving.value = true
        error.value = null
        message.value = null
        viewModelScope.launch {
            try {
                val cleaned = repository.deletePhoto(id)
                if (cleaned) message.value = "Photo deleted."
                else message.value = "Photo removed, but its stored file could not be cleaned up."
                done()
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not delete the photo. Please try again." }
            finally { saving.value = false }
        }
    }

    fun delete(project: ProjectEntity, done: () -> Unit) {
        if (saving.value) return
        saving.value = true
        error.value = null
        message.value = null
        viewModelScope.launch {
            try {
                if (repository.deleteIfUnreferenced(project.id)) {
                    message.value = "Project deleted."
                } else {
                    error.value = "This project has linked records or photos and cannot be deleted. Archive it to preserve its history."
                }
                done()
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not delete the project. Please try again." }
            finally { saving.value = false }
        }
    }

    fun addPhoto(projectId: Long, uri: android.net.Uri) {
        viewModelScope.launch {
            try { repository.addPhoto(projectId, uri) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not save the photo. Please try again." }
        }
    }
    fun save(project: ProjectEntity, done: () -> Unit) {
        if (saving.value) return
        saving.value = true
        error.value = null
        viewModelScope.launch {
            try { repository.save(project); done() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not save the project. Please try again." }
            finally { saving.value = false }
        }
    }
}

fun parseMoney(value: String): Long? {
    if (value.isBlank()) return null
    require(Regex("[0-9]+(\\.[0-9]{1,2})?").matches(value)) { "Enter a valid amount with up to two decimal places." }
    return BigDecimal(value).movePointRight(2).longValueExact()
}
fun moneyText(value: Long?): String = value?.let { BigDecimal.valueOf(it, 2).toPlainString() } ?: ""
fun validDate(value: String): Boolean {
    if (value.isBlank()) return true
    if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(value)) return false
    return try { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(value); true }
    catch (_: Exception) { false }
}
