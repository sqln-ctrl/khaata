package com.example.khaata.feature.attendance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import com.example.khaata.data.repository.*
import com.example.khaata.feature.projects.moneyText

@Composable
fun AttendanceScreen(repository: AttendanceRepository, workersRepository: WorkerRepository, projectsRepository: ProjectRepository, settlementRepository: WageSettlementRepository) {
    val vm: AttendanceViewModel = viewModel(factory = viewModelFactory { initializer { AttendanceViewModel(repository, workersRepository, projectsRepository, settlementRepository) } })
    val projects by vm.projects.collectAsStateWithLifecycle()
    val workers by vm.workers.collectAsStateWithLifecycle()
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val settlements by vm.settlements.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    var projectId by remember { mutableStateOf<Long?>(null) }
    var workerFilter by remember { mutableStateOf<Long?>(null) }
    var date by remember { mutableStateOf(AttendanceViewModel.today()) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var reviewing by remember { mutableStateOf(false) }
    var expectedStatus by remember { mutableStateOf<String?>(null) }
    var expectedHalf by remember { mutableStateOf<Long?>(null) }
    var status by remember { mutableStateOf("Present") }
    var halfAmount by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KhaataPageHeader("Attendance", "Record and review attendance by project and date.")
        Spacer(Modifier.height(4.dp))
        KhaataFormField(date, { date = it }, "Date (YYYY-MM-DD)")
        KhaataSectionCard("Project") {
            projects.forEach { project ->
                KhaataChoiceRow(project.name, projectId == project.id) { projectId = project.id; workerFilter = null }
            }
            if (projects.isEmpty()) Text("Create a project and assign workers to record attendance.", style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
        }
        val currentProject = projectId
        if (currentProject != null) {
            KhaataSectionCard("Worker filter") {
                KhaataChoiceRow("All workers", workerFilter == null) { workerFilter = null }
                workers.filter { w -> assignments.any { it.workerId == w.id && it.projectId == currentProject } }.forEach { worker ->
                    KhaataChoiceRow(worker.name, workerFilter == worker.id) { workerFilter = worker.id }
                }
            }
            Text("Attendance records", style = MaterialTheme.typography.titleSmall, color = KhaataDeepGreen)
            val visible = workers.filter { (workerFilter == null || workerFilter == it.id) && (vm.assigned(it.id, currentProject, date) || entries.any { e -> e.workerId == it.id && e.projectId == currentProject && e.date == date }) }
            if (visible.isEmpty()) Text("No workers assigned to this project on this date.", style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
            visible.forEach { worker ->
                val entry = entries.firstOrNull { it.workerId == worker.id && it.projectId == currentProject && it.date == date }
                Surface(onClick = { editingId = worker.id; expectedStatus = entry?.status; expectedHalf = entry?.halfDayMinor; status = entry?.status ?: "Present"; halfAmount = moneyText(entry?.halfDayMinor); vm.error.value = null },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = Color.White, border = BorderStroke(1.dp, KhaataBorder)) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(14.dp), color = KhaataPaleGreen, modifier = Modifier.size(48.dp).clearAndSetSemantics {}) {
                            Box(contentAlignment = Alignment.Center) { Text(worker.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = KhaataDeepGreen) }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(worker.name, style = MaterialTheme.typography.titleMedium, color = KhaataInk)
                            KhaataStatusBadge(entry?.let { if (it.status == "Half-day") "Half-day ? PKR ${moneyText(it.halfDayMinor)}" else it.status } ?: "Not marked")
                        }
                        Text("Mark or edit", style = MaterialTheme.typography.labelLarge, color = KhaataActionGreen)
                    }
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
    val id = editingId
    val selectedProject = projectId
    if (id != null && selectedProject != null) {
        AlertDialog(onDismissRequest = { if (!saving) editingId = null }, containerColor = Color.White, shape = RoundedCornerShape(24.dp),
            title = { KhaataPageHeader(workers.firstOrNull { it.id == id }?.name ?: "Attendance", date) }, text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Attendance status", style = MaterialTheme.typography.titleSmall, color = KhaataDeepGreen)
                    listOf("Present", "Absent", "Half-day").forEach { option ->
                        KhaataChoiceRow(option, status == option) { status = option }
                    }
                    if (status == "Half-day") KhaataFormField(halfAmount, { halfAmount = it }, "Half-day amount (PKR)", keyboardType = KeyboardType.Decimal)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }, confirmButton = { KhaataPrimaryButton("Save", enabled = !saving, onClick = {
                if (settlements.any { it.workerId == id && it.projectId == selectedProject && date >= it.periodStart && date < it.periodEndExclusive }) reviewing = true
                else vm.save(id, selectedProject, date, status, halfAmount) { editingId = null }
            }) }, dismissButton = { KhaataSecondaryButton("Cancel", enabled = !saving, onClick = { editingId = null }) })
    }
    if (reviewing && id != null && selectedProject != null) {
        AlertDialog(onDismissRequest = { if (!saving) reviewing = false }, containerColor = Color.White, shape = RoundedCornerShape(24.dp), title = { KhaataPageHeader("Review correction", "Settled attendance") }, text = {
            Column {
                Text("Date: $date\nPreviously: ${expectedStatus ?: "Not marked"}${expectedHalf?.let { " (PKR ${moneyText(it)})" } ?: ""}\nChange to: $status${if (status == "Half-day") " (PKR $halfAmount)" else ""}\n\nA separate wage adjustment will be recorded. Existing cash payments remain unchanged.")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }, confirmButton = { KhaataPrimaryButton("Confirm correction", enabled = !saving, onClick = { vm.save(id, selectedProject, date, status, halfAmount, reviewed = true, expectedStatus = expectedStatus, expectedHalf = expectedHalf) { reviewing = false; editingId = null } }) }, dismissButton = { KhaataSecondaryButton("Cancel", enabled = !saving, onClick = { reviewing = false }) })
    }
}
