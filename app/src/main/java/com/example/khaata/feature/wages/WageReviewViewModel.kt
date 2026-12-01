package com.example.khaata.feature.wages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.data.repository.AttendanceRepository
import com.example.khaata.data.repository.ProjectRepository
import com.example.khaata.data.repository.WorkerRepository
import com.example.khaata.data.repository.WorkerCashRepository
import com.example.khaata.data.repository.WagePaymentAllocationRepository
import com.example.khaata.data.repository.WageSettlementRepository
import com.example.khaata.core.database.WorkerCashEntity
import com.example.khaata.feature.projects.parseMoney
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.*

class WageReviewViewModel(attendance: AttendanceRepository, workersRepository: WorkerRepository, projects: ProjectRepository, private val cashRepository: WorkerCashRepository, private val allocationRepository: WagePaymentAllocationRepository, private val settlementRepository: WageSettlementRepository) : ViewModel() {
    val error = MutableStateFlow<String?>(null)
    val entries = attendance.observeAttendance().catch { error.value = "Could not load attendance." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val workers = workersRepository.observeWorkers().catch { error.value = "Could not load workers." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val projects = projects.observeProjects().catch { error.value = "Could not load projects." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val assignments = workersRepository.observeAssignments().catch { error.value = "Could not load assignments." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val cash = cashRepository.observeAll().catch { error.value = "Could not load worker cash records." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allocations = allocationRepository.observeAll().catch { error.value = "Could not load payment allocations." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val settlements = settlementRepository.observeSettlements().catch { error.value = "Could not load settlements." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val advanceAllocations = settlementRepository.observeAdvanceAllocations().catch { error.value = "Could not load advance allocations." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adjustments = settlementRepository.observeAdjustments().catch { error.value = "Could not load adjustments." }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val saving = MutableStateFlow(false)
    fun settle(workerId: Long, projectId: Long, date: String, done: () -> Unit) {
        if (saving.value) return
        saving.value = true; error.value = null
        viewModelScope.launch {
            try { settlementRepository.settle(workerId, projectId, date); done() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not settle this period. Check attendance and whether it was already settled." }
            finally { saving.value = false }
        }
    }
    fun allocatePayment(paymentId: Long, date: String, amount: String, done: () -> Unit) {
        val minor = try { parseMoney(amount) } catch (_: Exception) { null }
        if (minor == null || minor <= 0) { error.value = "Enter a positive amount."; return }
        if (saving.value) return
        saving.value = true; error.value = null
        viewModelScope.launch {
            try { allocationRepository.allocate(paymentId, date, minor); done() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not allocate payment. Check the date and available amount." }
            finally { saving.value = false }
        }
    }
    fun recordCash(workerId: Long, projectId: Long, date: String, kind: String, amount: String, done: () -> Unit) {
        val minor = try { parseMoney(amount) } catch (_: Exception) { null }
        if (minor == null || minor <= 0) { error.value = "Enter a positive amount."; return }
        if (saving.value) return
        saving.value = true; error.value = null
        viewModelScope.launch {
            try { cashRepository.record(WorkerCashEntity(workerId = workerId, projectId = projectId, date = date, kind = kind, amountMinor = minor)); done() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not save the cash record. Check the date and assignment." }
            finally { saving.value = false }
        }
    }
    fun remainingAdvances(workerId: Long, projectId: Long): Long {
        val advances = cash.value.filter { it.workerId == workerId && it.projectId == projectId && it.kind == "Advance" }
        return advances.fold(0L) { total, advance ->
            val used = advanceAllocations.value.filter { it.advanceId == advance.id }.fold(0L) { sum, item -> Math.addExact(sum, item.amountMinor) }
            Math.addExact(total, Math.subtractExact(advance.amountMinor, used))
        }
    }
    fun review(workerId: Long, projectId: Long, date: String): WageReview? = try {
        val period = WageCalculator.periodContaining(date)
        val days = entries.value.filter { it.workerId == workerId && it.projectId == projectId && period.contains(it.date) }
        val paymentIds = cash.value.filter { it.workerId == workerId && it.projectId == projectId && it.kind == "Wage payment" }.map { it.id }.toSet()
        val paid = allocations.value.filter { it.paymentId in paymentIds && it.periodStart == period.start }.fold(0L) { sum, item -> Math.addExact(sum, item.amountMinor) }
        val summary = WageCalculator.summarize(days.map { WageDay(it.status, it.dailyRateMinor, it.halfDayMinor) })
        val settlement = settlements.value.firstOrNull { it.workerId == workerId && it.projectId == projectId && it.periodStart == period.start }
        val advance = if (settlement == null) 0L else advanceAllocations.value.filter { it.settlementId == settlement.id }.fold(0L) { sum, item -> Math.addExact(sum, item.amountMinor) }
        val adjustedGross = if (settlement == null) summary.grossMinor else adjustments.value.filter { it.settlementId == settlement.id }.fold(settlement.grossMinor) { sum, item -> Math.addExact(sum, item.deltaMinor) }
        WageReview(period, summary, paid, advance, Math.subtractExact(Math.subtractExact(adjustedGross, advance), paid), settlement != null)
    } catch (_: IllegalArgumentException) { null } catch (_: ArithmeticException) { null }
}

data class WageReview(val period: WagePeriod, val summary: WageSummary, val paidMinor: Long, val advanceMinor: Long, val balanceMinor: Long, val settled: Boolean)
