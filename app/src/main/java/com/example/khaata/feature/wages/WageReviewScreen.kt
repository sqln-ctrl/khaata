package com.example.khaata.feature.wages

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import com.example.khaata.core.designsystem.*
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
        KhaataPageHeader("Weekly wages", "Review wages, advances and payments by project and worker.")
        Spacer(Modifier.height(4.dp))
        KhaataFormField(date, { date = it }, "Date (YYYY-MM-DD)")
        KhaataSectionCard("Project") {
            if (projects.isEmpty()) Text("No projects available.", color = KhaataSecondaryText)
            projects.forEach { project ->
                KhaataChoiceRow(project.name, projectId == project.id) { projectId = project.id; workerId = null }
            }
        }
        val selectedProject = projectId
        if (selectedProject != null) {
            KhaataSectionCard("Worker") {
                workers.filter { worker -> assignments.any { it.workerId == worker.id && it.projectId == selectedProject } }.forEach { worker ->
                    KhaataChoiceRow(worker.name, workerId == worker.id) { workerId = worker.id }
                }
            }
            val selectedWorker = workerId
            if (selectedWorker != null) {
                val review = remember(selectedWorker, selectedProject, date, entries, cash, allocations, settlements, advanceAllocations, adjustments) { vm.review(selectedWorker, selectedProject, date) }
                val remainingAdvance = remember(selectedWorker, selectedProject, cash, advanceAllocations) { try { vm.remainingAdvances(selectedWorker, selectedProject) } catch (_: ArithmeticException) { null } }
                if (review == null) {
                    Text("Enter a valid date and check attendance amounts.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    remainingAdvance?.let { Text("Outstanding advance for this project: PKR ${moneyText(it)}", style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText) }
                } else {
                    KhaataSectionCard("Weekly summary") {
                        Text("${review.period.start} to ${review.period.endExclusive} (end exclusive)", style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
                        KhaataStatusBadge(if (review.settled) "Settled" else "Unsettled")
                        KhaataInfoRow("Present", review.summary.fullDays.toString())
                        KhaataInfoRow("Half-day", review.summary.halfDays.toString())
                        KhaataInfoRow("Absent", review.summary.absences.toString())
                        HorizontalDivider(color = KhaataBorder)
                        KhaataInfoRow("Gross earned", "PKR ${moneyText(review.summary.grossMinor)}", emphasized = true)
                        KhaataInfoRow("Payments allocated", "PKR ${moneyText(review.paidMinor)}")
                        KhaataInfoRow("Advances allocated", "PKR ${moneyText(review.advanceMinor)}")
                        val balance = review.balanceMinor
                        KhaataInfoRow(if (balance >= 0) "Balance" else "Credit", "PKR ${moneyText(if (balance >= 0) balance else -balance)}", emphasized = true)
                        remainingAdvance?.let { KhaataInfoRow("Outstanding advance for this project", "PKR ${moneyText(it)}") }
                        if (!review.settled) {
                            Text("Unsettled: the balance does not yet include advances.", style = MaterialTheme.typography.bodySmall, color = KhaataSecondaryText)
                            KhaataPrimaryButton("Settle week", enabled = !saving, onClick = { confirmSettlement = true }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    if (review.settled) {
                        val settlement = settlements.firstOrNull { it.workerId == selectedWorker && it.projectId == selectedProject && it.periodStart == review.period.start }
                        val corrections = adjustments.filter { it.settlementId == settlement?.id }
                        if (corrections.isNotEmpty()) KhaataSectionCard("Corrections") {
                            corrections.forEach { item ->
                                KhaataInfoRow(item.date, "${item.previousStatus ?: "Not marked"} to ${item.newStatus}; wage change PKR ${moneyText(item.deltaMinor)}")
                            }
                        }
                    }
                }
                KhaataPrimaryButton("Record advance or payment", onClick = { cashDate = AttendanceViewModel.today(); cashAmount = ""; vm.error.value = null; recording = true }, modifier = Modifier.fillMaxWidth())
                KhaataSectionCard("Cash history") {
                    if (cash.none { it.workerId == selectedWorker && it.projectId == selectedProject }) Text("No cash records yet.", color = KhaataSecondaryText)
                    cash.filter { it.workerId == selectedWorker && it.projectId == selectedProject }.forEach { item ->
                        val allocated = allocations.filter { it.paymentId == item.id }.sumOf { it.amountMinor }
                        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = KhaataBackground, border = BorderStroke(1.dp, KhaataBorder)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.kind, style = MaterialTheme.typography.titleSmall, color = KhaataDeepGreen)
                                Text(item.date, style = MaterialTheme.typography.bodySmall, color = KhaataSecondaryText)
                                Text("PKR ${moneyText(item.amountMinor)}", style = MaterialTheme.typography.titleMedium, color = KhaataInk)
                                if (item.kind == "Wage payment" && allocated < item.amountMinor) {
                                    KhaataSecondaryButton("Allocate PKR ${moneyText(item.amountMinor - allocated)}", onClick = { allocationAmount = moneyText(item.amountMinor - allocated); vm.error.value = null; allocatingPaymentId = item.id })
                                }
                            }
                        }
                    }
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
    if (confirmSettlement && workerId != null && projectId != null) {
        AlertDialog(onDismissRequest = { if (!saving) confirmSettlement = false }, containerColor = com.example.khaata.core.designsystem.KhaataSheet, shape = RoundedCornerShape(12.dp),
            title = { KhaataPageHeader("Settle wage week?") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { Text("Outstanding advances from this project will be applied to earned wages. Attendance corrections will require review."); error?.let { Text(it, color = MaterialTheme.colorScheme.error) } } },
            confirmButton = { KhaataPrimaryButton("Settle", enabled = !saving, onClick = { vm.settle(workerId!!, projectId!!, date) { confirmSettlement = false } }) },
            dismissButton = { KhaataSecondaryButton("Cancel", enabled = !saving, onClick = { confirmSettlement = false }) })
    }
    val paymentToAllocate = allocatingPaymentId
    if (paymentToAllocate != null) {
        AlertDialog(onDismissRequest = { if (!saving) allocatingPaymentId = null }, containerColor = com.example.khaata.core.designsystem.KhaataSheet, shape = RoundedCornerShape(12.dp),
            title = { KhaataPageHeader("Allocate wage payment") }, text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Allocate to the wage week containing $date.", style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
                    KhaataFormField(allocationAmount, { allocationAmount = it }, "Amount (PKR)", keyboardType = KeyboardType.Decimal)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }, confirmButton = { KhaataPrimaryButton("Allocate", enabled = !saving, onClick = { vm.allocatePayment(paymentToAllocate, date, allocationAmount) { allocatingPaymentId = null } }) },
            dismissButton = { KhaataSecondaryButton("Cancel", enabled = !saving, onClick = { allocatingPaymentId = null }) })
    }
    if (recording && workerId != null && projectId != null) {
        AlertDialog(onDismissRequest = { if (!saving) recording = false }, containerColor = com.example.khaata.core.designsystem.KhaataSheet, shape = RoundedCornerShape(12.dp),
            title = { KhaataPageHeader("Record worker cash", "Choose a type, date and amount.") }, text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("Advance", "Wage payment").forEach { option -> KhaataChoiceRow(option, cashKind == option) { cashKind = option } }
                    KhaataFormField(cashDate, { cashDate = it }, "Payment date (YYYY-MM-DD)")
                    KhaataFormField(cashAmount, { cashAmount = it }, "Amount (PKR)", keyboardType = KeyboardType.Decimal)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }, confirmButton = { KhaataPrimaryButton("Save", enabled = !saving, onClick = { vm.recordCash(workerId!!, projectId!!, cashDate, cashKind, cashAmount) { recording = false } }) },
            dismissButton = { KhaataSecondaryButton("Cancel", enabled = !saving, onClick = { recording = false }) })
    }
}
