package com.example.khaata.feature.finance

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.core.database.FinanceTransactionEntity
import com.example.khaata.data.repository.*
import com.example.khaata.feature.attendance.AttendanceViewModel
import com.example.khaata.feature.projects.moneyText
import com.example.khaata.feature.projects.parseMoney
import com.example.khaata.feature.projects.validDate
import com.example.khaata.feature.wages.WageCalculator
import com.example.khaata.feature.wages.WageDay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class FinanceDraft(val id: Long = 0, val projectId: Long, val kind: String, val amount: String = "", val date: String = AttendanceViewModel.today(), val category: String = "", val reference: String = "", val notes: String = "", val newPhotos: List<Uri> = emptyList(), val removedPhotoIds: Set<Long> = emptySet())
data class LaborPreview(val workerId: Long, val workerName: String, val start: String, val end: String, val earned: Long, val posted: Long, val unposted: Long)

class FinanceViewModel(private val repository: FinanceRepository, projectsRepository: ProjectRepository, workersRepository: WorkerRepository, attendanceRepository: AttendanceRepository) : ViewModel() {
    val error = MutableStateFlow<String?>(null)
    val saving = MutableStateFlow(false)
    val projectId = MutableStateFlow<Long?>(null)
    val draft = MutableStateFlow<FinanceDraft?>(null)
    val cameraUri = MutableStateFlow<Uri?>(null)
    val projects = projectsRepository.observeProjects().catch { error.value = "Could not load projects." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val workers = workersRepository.observeWorkers().catch { error.value = "Could not load workers." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val attendance = attendanceRepository.observeAttendance().catch { error.value = "Could not load attendance." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val transactions = repository.observeTransactions().catch { error.value = "Could not load transactions." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val photos = repository.observePhotos().catch { error.value = "Could not load receipts." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val postings = repository.observeLaborPostings().catch { error.value = "Could not load labor costs." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun photoFile(name: String) = repository.photoFile(name)
    fun edit(transaction: FinanceTransactionEntity) { error.value = null; draft.value = FinanceDraft(transaction.id, transaction.projectId, transaction.kind, moneyText(transaction.amountMinor), transaction.date, transaction.category, transaction.reference, transaction.notes) }
    fun add(kind: String) { val id = projectId.value ?: return; error.value = null; draft.value = FinanceDraft(projectId = id, kind = kind) }
    fun update(transform: (FinanceDraft) -> FinanceDraft) { draft.value = draft.value?.let(transform) }
    fun photoSelected(uri: Uri?) { if (uri != null) update { it.copy(newPhotos = it.newPhotos + uri) } }
    fun prepareCamera(): Uri? = try { repository.newCameraUri().also { cameraUri.value = it } } catch (_: Exception) { error.value = "Could not open camera."; null }
    fun cameraResult(success: Boolean) { val uri = cameraUri.value; cameraUri.value = null; if (success) photoSelected(uri) }
    fun save() {
        val item = draft.value ?: return
        val amount = try { parseMoney(item.amount) } catch (_: Exception) { null }
        if (amount == null || amount <= 0 || item.date.isBlank() || !validDate(item.date) || (item.kind == "Expense" && item.category.isBlank())) { error.value = "Enter a valid amount and date, and a category for expenses."; return }
        if (saving.value) return
        saving.value = true; error.value = null
        viewModelScope.launch {
            try {
                repository.save(FinanceTransactionEntity(item.id, item.projectId, item.kind, amount, item.date, item.category.trim(), item.reference.trim(), item.notes.trim()), item.newPhotos, item.removedPhotoIds)
                draft.value = null
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { error.value = "Could not save this record or its photos." }
            finally { saving.value = false }
        }
    }
    fun previews(project: Long): List<LaborPreview> {
        val relevant = attendance.value.filter { it.projectId == project }
        return relevant.groupBy { it.workerId to WageCalculator.periodContaining(it.date).start }.map { (key, rows) ->
            val period = WageCalculator.periodContaining(key.second)
            val earned = WageCalculator.summarize(rows.map { WageDay(it.status, it.dailyRateMinor, it.halfDayMinor) }).grossMinor
            val posted = postings.value.filter { it.projectId == project && it.workerId == key.first && it.periodStart == key.second }.fold(0L) { sum, row -> Math.addExact(sum, row.amountMinor) }
            LaborPreview(key.first, workers.value.firstOrNull { it.id == key.first }?.name ?: "Worker", period.start, period.endExclusive, earned, posted, Math.subtractExact(earned, posted))
        }.sortedByDescending { it.start }
    }
    fun clientBalance(project: Long): Long? = projects.value.firstOrNull { it.id == project }?.contractMinor?.let { contract -> calculateClientBalance(contract, transactions.value.filter { it.projectId == project && it.kind == "Client payment" }.map { it.amountMinor }) }
    fun post(project: Long, worker: Long, week: String, expectedMinor: Long) {
        if (saving.value) return
        saving.value = true; error.value = null
        viewModelScope.launch {
            try { repository.postLabor(project, worker, week, AttendanceViewModel.today(), expectedMinor) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not post labor cost. It may already be up to date." }
            finally { saving.value = false }
        }
    }
}
