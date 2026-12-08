package com.example.khaata.feature.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.data.repository.*
import com.example.khaata.core.database.AttendanceChange
import com.example.khaata.feature.projects.parseMoney
import com.example.khaata.feature.projects.validDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AttendanceViewModel(private val repository: AttendanceRepository, workersRepository: WorkerRepository, projectsRepository: ProjectRepository, settlementsRepository: WageSettlementRepository) : ViewModel() {
    val error = MutableStateFlow<String?>(null)
    val saving = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)
    fun saveRoster(projectId: Long, date: String, changes: List<AttendanceChange>, reviewed: Boolean, done: () -> Unit) {
        if (!validDate(date) || date.isBlank()) { error.value = "Enter a valid date in YYYY-MM-DD format."; return }
        if (changes.isEmpty()) { error.value = "Select attendance to save."; return }
        if (saving.value) return
        saving.value = true; error.value = null; message.value = null
        viewModelScope.launch {
            try { repository.saveRoster(projectId, date, changes, reviewed); message.value = "Attendance saved."; done() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not save attendance. Records may have changed or require settlement review; reload and try again." }
            finally { saving.value = false }
        }
    }
    val settlements = settlementsRepository.observeSettlements().catch { error.value = "Could not load settlements." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val entries = repository.observeAttendance().catch { error.value = "Could not load attendance." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val workers = workersRepository.observeWorkers().catch { error.value = "Could not load workers." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val assignments = workersRepository.observeAssignments().catch { error.value = "Could not load assignments." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val projects = projectsRepository.observeProjects().catch { error.value = "Could not load projects." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun assigned(workerId: Long, projectId: Long, date: String): Boolean {
        if (!validDate(date) || date.isBlank()) return false
        val start = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(date)!!.time
        val end = Calendar.getInstance().apply { timeInMillis = start; add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
        return assignments.value.any { it.workerId == workerId && it.projectId == projectId && it.startedAt < end && (it.endedAt == null || it.endedAt > start) }
    }
    fun save(workerId: Long, projectId: Long, date: String, status: String, amount: String, reviewed: Boolean = false, expectedStatus: String? = null, expectedHalf: Long? = null, done: () -> Unit) {
        val half = if (status == "Half-day") try { parseMoney(amount) } catch (_: Exception) { null } else null
        if (!validDate(date) || date.isBlank()) { error.value = "Enter a valid date in YYYY-MM-DD format."; return }
        if (status == "Half-day" && half == null) { error.value = "Enter the half-day amount in PKR."; return }
        if (saving.value) return
        saving.value = true; error.value = null
        viewModelScope.launch {
            try { repository.save(workerId, projectId, date, status, half, reviewed, expectedStatus, expectedHalf); done() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not save attendance. Check the worker assignment and date." }
            finally { saving.value = false }
        }
    }
    companion object { fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
}

