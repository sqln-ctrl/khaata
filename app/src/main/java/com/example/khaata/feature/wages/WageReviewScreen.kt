package com.example.khaata.feature.wages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.khaata.data.repository.AttendanceRepository
import com.example.khaata.data.repository.ProjectRepository
import com.example.khaata.data.repository.WorkerRepository
import com.example.khaata.data.repository.WorkerCashRepository
import com.example.khaata.data.repository.WagePaymentAllocationRepository
import com.example.khaata.data.repository.WageSettlementRepository
import com.example.khaata.feature.attendance.AttendanceViewModel
import com.example.khaata.feature.projects.moneyText

@Composable
fun WageReviewScreen(attendance: AttendanceRepository, workersRepository: WorkerRepository, projectsRepository: ProjectRepository, cashRepository: WorkerCashRepository, allocationRepository: WagePaymentAllocationRepository, settlementRepository: WageSettlementRepository) {
    val vm: WageReviewViewModel = viewModel(factory = viewModelFactory { initializer { WageReviewViewModel(attendance, workersRepository, projectsRepository, cashRepository, allocationRepository, settlementRepository) } })
    val projects by vm.projects.collectAsStateWithLifecycle()
    val workers by vm.workers.collectAsStateWithLifecycle()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val cash by vm.cash.collectAsStateWithLifecycle()
    val allocations by vm.allocations.collectAsStateWithLifecycle()
    val settlements by vm.settlements.collectAsStateWithLifecycle()
    val advanceAllocations by vm.advanceAllocations.collectAsStateWithLifecycle()
    val adjustments by vm.adjustments.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var projectId by remember { mutableStateOf<Long?>(null) }
    var workerId by remember { mutableStateOf<Long?>(null) }
    var date by remember { mutableStateOf(AttendanceViewModel.today()) }
    var allocatingPaymentId by remember { mutableStateOf<Long?>(null) }
    var allocationAmount by remember { mutableStateOf("") }
    var confirmSettlement by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var cashKind by remember { mutableStateOf("Advance") }
    var cashDate by remember { mutableStateOf(AttendanceViewModel.today()) }
    var cashAmount by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Weekly wages", style = MaterialTheme.typography.headlineMedium)
        Text("Select a project, worker and date to review earned wages.")
        OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
        Text("Project", style = MaterialTheme.typography.titleSmall)
        projects.forEach { project ->
            Row(Modifier.fillMaxWidth().clickable { projectId = project.id; workerId = null }) {
                RadioButton(projectId == project.id, onClick = { projectId = project.id; workerId = null }); Text(project.name)
            }
        }
        val selectedProject = projectId
        if (selectedProject != null) {
            Text("Worker", style = MaterialTheme.typography.titleSmall)
            workers.filter { worker -> assignments.any { it.workerId == worker.id && it.projectId == selectedProject } }.forEach { worker ->
                Row(Modifier.fillMaxWidth().clickable { workerId = worker.id }) {
                    RadioButton(workerId == worker.id, onClick = { workerId = worker.id }); Text(worker.name)
                }
            }
            val selectedWorker = workerId
            if (selectedWorker != null) {
                Button(onClick = { cashDate = AttendanceViewModel.today(); cashAmount = ""; vm.error.value = null; recording = true }) { Text("Record advance or payment") }
                Text("Cash history", style = MaterialTheme.typography.titleSmall)
                cash.filter { it.workerId == selectedWorker && it.projectId == selectedProject }.forEach { item ->
                    val allocated = allocations.filter { it.paymentId == item.id }.sumOf { it.amountMinor }
                    Text("${item.date} - ${item.kind} - PKR ${moneyText(item.amountMinor)}")
                    if (item.kind == "Wage payment" && allocated < item.amountMinor) {
                        TextButton(onClick = { allocationAmount = moneyText(item.amountMinor - allocated); vm.error.value = null; allocatingPaymentId = item.id }) { Text("Allocate PKR ${moneyText(item.amountMinor - allocated)}") }
                    }
                }
                val review = remember(selectedWorker, selectedProject, date, entries, cash, allocations, settlements, advanceAllocations, adjustments) { vm.review(selectedWorker, selectedProject, date) }
                val remainingAdvance = remember(selectedWorker, selectedProject, cash, advanceAllocations) { try { vm.remainingAdvances(selectedWorker, selectedProject) } catch (_: ArithmeticException) { null } }
                remainingAdvance?.let { Text("Outstanding advance for this project: PKR ${moneyText(it)}") }
                if (review == null) Text("Enter a valid date and check attendance amounts.", color = MaterialTheme.colorScheme.error)
                else Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${review.period.start} to ${review.period.endExclusive} (end exclusive)", style = MaterialTheme.typography.titleSmall)
                        Text("Present: ${review.summary.fullDays} · Half-day: ${review.summary.halfDays} · Absent: ${review.summary.absences}")
                        Text("Gross earned: PKR ${moneyText(review.summary.grossMinor)}", style = MaterialTheme.typography.titleMedium)
                        Text("Payments allocated: PKR ${moneyText(review.paidMinor)}")
                        Text("Advances allocated: PKR ${moneyText(review.advanceMinor)}")
                        val balance = review.balanceMinor
                        Text(if (balance >= 0) "Balance: PKR ${moneyText(balance)}" else "Credit: PKR ${moneyText(-balance)}")
                    }
                }
                if (review != null && !review.settled) {
                    Text("Unsettled: the balance does not yet include advances.")
                    Button(enabled = !saving, onClick = { confirmSettlement = true }) { Text("Settle week") }
                } else if (review?.settled == true) {
                    Text("Settled")
                    val settlement = settlements.firstOrNull { it.workerId == selectedWorker && it.projectId == selectedProject && it.periodStart == review.period.start }
                    adjustments.filter { it.settlementId == settlement?.id }.forEach { item ->
                        Text("Correction ${item.date}: ${item.previousStatus ?: "Not marked"} to ${item.newStatus}; wage change PKR ${moneyText(item.deltaMinor)}")
                    }
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
    if (confirmSettlement && workerId != null && projectId != null) {
        AlertDialog(onDismissRequest = { if (!saving) confirmSettlement = false }, title = { Text("Settle wage week?") }, text = { Column { Text("Outstanding advances from this project will be applied to earned wages. Attendance corrections will require review."); error?.let { Text(it, color = MaterialTheme.colorScheme.error) } } }, confirmButton = { TextButton(enabled = !saving, onClick = { vm.settle(workerId!!, projectId!!, date) { confirmSettlement = false } }) { Text("Settle") } }, dismissButton = { TextButton(enabled = !saving, onClick = { confirmSettlement = false }) { Text("Cancel") } })
    }
    val paymentToAllocate = allocatingPaymentId
    if (paymentToAllocate != null) {
        AlertDialog(onDismissRequest = { if (!saving) allocatingPaymentId = null }, title = { Text("Allocate wage payment") }, text = {
            Column {
                Text("Allocate to the wage week containing $date.")
                OutlinedTextField(allocationAmount, { allocationAmount = it }, label = { Text("Amount (PKR)") }, singleLine = true)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }, confirmButton = { TextButton(enabled = !saving, onClick = { vm.allocatePayment(paymentToAllocate, date, allocationAmount) { allocatingPaymentId = null } }) { Text("Allocate") } }, dismissButton = { TextButton(enabled = !saving, onClick = { allocatingPaymentId = null }) { Text("Cancel") } })
    }
    if (recording && workerId != null && projectId != null) {
        AlertDialog(onDismissRequest = { if (!saving) recording = false }, title = { Text("Record worker cash") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                listOf("Advance", "Wage payment").forEach { option -> Row(Modifier.clickable { cashKind = option }) { RadioButton(cashKind == option, onClick = { cashKind = option }); Text(option) } }
                OutlinedTextField(cashDate, { cashDate = it }, label = { Text("Payment date (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(cashAmount, { cashAmount = it }, label = { Text("Amount (PKR)") }, singleLine = true)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }, confirmButton = { TextButton(enabled = !saving, onClick = { vm.recordCash(workerId!!, projectId!!, cashDate, cashKind, cashAmount) { recording = false } }) { Text("Save") } }, dismissButton = { TextButton(enabled = !saving, onClick = { recording = false }) { Text("Cancel") } })
    }
}
