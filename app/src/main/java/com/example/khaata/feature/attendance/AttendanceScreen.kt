package com.example.khaata.feature.attendance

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
        Text("Attendance", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
        Text("Project", style = MaterialTheme.typography.titleSmall)
        projects.forEach { project ->
            Row(Modifier.fillMaxWidth().clickable { projectId = project.id; workerFilter = null }) {
                RadioButton(projectId == project.id, onClick = { projectId = project.id; workerFilter = null }); Text(project.name)
            }
        }
        if (projects.isEmpty()) Text("Create a project and assign workers to record attendance.")
        val currentProject = projectId
        if (currentProject != null) {
            Text("Worker filter", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.clickable { workerFilter = null }) { RadioButton(workerFilter == null, onClick = { workerFilter = null }); Text("All workers") }
            workers.filter { w -> assignments.any { it.workerId == w.id && it.projectId == currentProject } }.forEach { worker ->
                Row(Modifier.clickable { workerFilter = worker.id }) { RadioButton(workerFilter == worker.id, onClick = { workerFilter = worker.id }); Text(worker.name) }
            }
            val visible = workers.filter { (workerFilter == null || workerFilter == it.id) && (vm.assigned(it.id, currentProject, date) || entries.any { e -> e.workerId == it.id && e.projectId == currentProject && e.date == date }) }
            if (visible.isEmpty()) Text("No workers assigned to this project on this date.")
            visible.forEach { worker ->
                val entry = entries.firstOrNull { it.workerId == worker.id && it.projectId == currentProject && it.date == date }
                Card(Modifier.fillMaxWidth().clickable { editingId = worker.id; expectedStatus = entry?.status; expectedHalf = entry?.halfDayMinor; status = entry?.status ?: "Present"; halfAmount = moneyText(entry?.halfDayMinor); vm.error.value = null }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(worker.name, style = MaterialTheme.typography.titleMedium)
                        Text(entry?.let { if (it.status == "Half-day") "Half-day · PKR ${moneyText(it.halfDayMinor)}" else it.status } ?: "Not marked")
                        Text("Mark or edit", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
    val id = editingId
    val selectedProject = projectId
    if (id != null && selectedProject != null) {
        AlertDialog(onDismissRequest = { if (!saving) editingId = null }, title = { Text(workers.firstOrNull { it.id == id }?.name ?: "Attendance") }, text = {
            Column {
                Text(date)
                listOf("Present", "Absent", "Half-day").forEach { option -> Row(Modifier.clickable { status = option }) { RadioButton(status == option, onClick = { status = option }); Text(option) } }
                if (status == "Half-day") OutlinedTextField(halfAmount, { halfAmount = it }, label = { Text("Half-day amount (PKR)") }, singleLine = true)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }, confirmButton = { TextButton(enabled = !saving, onClick = {
            if (settlements.any { it.workerId == id && it.projectId == selectedProject && date >= it.periodStart && date < it.periodEndExclusive }) reviewing = true
            else vm.save(id, selectedProject, date, status, halfAmount) { editingId = null }
        }) { Text("Save") } }, dismissButton = { TextButton(enabled = !saving, onClick = { editingId = null }) { Text("Cancel") } })
    }
    if (reviewing && id != null && selectedProject != null) {
        AlertDialog(onDismissRequest = { if (!saving) reviewing = false }, title = { Text("Review settled attendance correction") }, text = {
            Column {
                Text("Date: $date\nPreviously: ${expectedStatus ?: "Not marked"}${expectedHalf?.let { " (PKR ${moneyText(it)})" } ?: ""}\nChange to: $status${if (status == "Half-day") " (PKR $halfAmount)" else ""}\n\nA separate wage adjustment will be recorded. Existing cash payments remain unchanged.")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }, confirmButton = { TextButton(enabled = !saving, onClick = { vm.save(id, selectedProject, date, status, halfAmount, reviewed = true, expectedStatus = expectedStatus, expectedHalf = expectedHalf) { reviewing = false; editingId = null } }) { Text("Confirm correction") } }, dismissButton = { TextButton(enabled = !saving, onClick = { reviewing = false }) { Text("Cancel") } })
    }
}
