package com.example.khaata.feature.workers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.core.database.WorkerEntity
import com.example.khaata.data.repository.WorkerRepository
import com.example.khaata.data.repository.ProjectRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class WorkerViewModel(private val workersRepository: WorkerRepository, projectsRepository: ProjectRepository) : ViewModel() {
    val workers = workersRepository.observeWorkers().catch { error.value = "Could not load workers." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val assignments = workersRepository.observeAssignments().catch { error.value = "Could not load assignments." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val projects = projectsRepository.observeProjects().catch { error.value = "Could not load projects." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val error = MutableStateFlow<String?>(null)
    val saving = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)
    fun delete(worker: WorkerEntity, done: () -> Unit) {
        if (saving.value) return
        saving.value = true
        error.value = null
        message.value = null
        viewModelScope.launch {
            try {
                if (workersRepository.deleteIfNoHistory(worker.id)) message.value = "Worker deleted."
                else error.value = "This worker has project or labor history. Archive the worker to preserve it."
                done()
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not delete the worker. Please try again." }
            finally { saving.value = false }
        }
    }
    fun save(worker: WorkerEntity, projectId: Long?, done: () -> Unit) {
        if (saving.value) return
        saving.value = true
        error.value = null
        viewModelScope.launch {
            try { workersRepository.save(worker, projectId); done() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not save worker. Check the project and try again." }
            finally { saving.value = false }
        }
    }
}
