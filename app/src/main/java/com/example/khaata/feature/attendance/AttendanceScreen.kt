package com.example.khaata.feature.attendance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.khaata.core.database.AttendanceChange
import com.example.khaata.core.designsystem.*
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
    val message by vm.message.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    var projectId by remember { mutableStateOf<Long?>(null) }
    var date by remember { mutableStateOf(AttendanceViewModel.today()) }
    var reviewing by remember { mutableStateOf(false) }
    var halfWorkerId by remember { mutableStateOf<Long?>(null) }
    var halfAmount by remember { mutableStateOf("") }
    val changes = remember(projectId, date) { mutableStateMapOf<Long, AttendanceChange>() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KhaataPageHeader("Attendance", "Mark attendance by project and date.")
        KhaataFormField(date, { if (!saving) { date = it; vm.error.value = null; vm.message.value = null } }, "Date (YYYY-MM-DD)")
        KhaataSectionCard("Project") {
            projects.forEach { project ->
                KhaataChoiceRow(project.name, projectId == project.id) { if (!saving) { projectId = project.id; vm.error.value = null; vm.message.value = null } }
            }
            if (projects.isEmpty()) Text("Create a project and assign workers to record attendance.", color = KhaataSecondaryText)
        }
        val selectedProject = projectId
        if (selectedProject != null) {
            Text("Worker roster", style = MaterialTheme.typography.titleMedium, color = KhaataDeepGreen)
            Text("P = Present   A = Absent", style = MaterialTheme.typography.bodySmall, color = KhaataSecondaryText)
            val visible = workers.filter { (assignments.isNotEmpty() && vm.assigned(it.id, selectedProject, date)) || entries.any { e -> e.workerId == it.id && e.projectId == selectedProject && e.date == date } }
            if (visible.isEmpty()) Text("No workers assigned to this project on this date.", color = KhaataSecondaryText)
            visible.forEach { worker ->
                val entry = entries.firstOrNull { it.workerId == worker.id && it.projectId == selectedProject && it.date == date }
                val current = changes[worker.id]?.status ?: entry?.status
                Surface(shape = RoundedCornerShape(12.dp), color = com.example.khaata.core.designsystem.KhaataSheet, border = BorderStroke(1.dp, KhaataBorder), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(worker.name, style = MaterialTheme.typography.titleMedium, color = KhaataInk)
                            if (entry?.status == "Half-day" && changes[worker.id] == null) Text("Recorded: Half-day (PKR ${moneyText(entry.halfDayMinor)})", style = MaterialTheme.typography.bodySmall, color = KhaataSecondaryText)
                        }
                        listOf("Present" to KhaataSuccess, "Absent" to KhaataError).forEach { (option, color) ->
                            val selected = current == option
                            OutlinedButton(onClick = {
                                val previous = changes[worker.id]
                                val baselineStatus = if (previous != null) previous.expectedStatus else entry?.status
                                if (option == baselineStatus) changes.remove(worker.id)
                                else changes[worker.id] = AttendanceChange(worker.id, option, if (previous != null) previous.expectedId else entry?.id, baselineStatus, if (previous != null) previous.expectedHalf else entry?.halfDayMinor)
                                vm.error.value = null; vm.message.value = null
                            }, enabled = !saving, modifier = Modifier.size(48.dp).semantics { role = Role.RadioButton; this.selected = selected; contentDescription = "$option for ${worker.name}" },
                                shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(0.dp), border = BorderStroke(1.dp, color),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (selected) color else com.example.khaata.core.designsystem.KhaataSheet, contentColor = if (selected) OnPrimary else color)) {
                                Text(if (option == "Present") "P" else "A", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
                TextButton(enabled = !saving && changes.isEmpty(), onClick = {
                    halfWorkerId = worker.id
                    halfAmount = if (entry?.status == "Half-day") moneyText(entry.halfDayMinor) else ""
                    vm.error.value = null
                }) { Text("Enter half-day amount for ${worker.name}") }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            message?.let { Text(it, color = KhaataActionGreen) }
            if (saving) CircularProgressIndicator(Modifier.size(24.dp))
            KhaataPrimaryButton("Save Attendance", enabled = !saving && changes.isNotEmpty(), modifier = Modifier.fillMaxWidth(), onClick = {
                if (changes.values.any { c -> settlements.any { it.workerId == c.workerId && it.projectId == selectedProject && date >= it.periodStart && date < it.periodEndExclusive } }) reviewing = true
                else vm.saveRoster(selectedProject, date, changes.values.toList(), false) { changes.clear() }
            })
        } else error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
    val halfId = halfWorkerId
    val halfProject = projectId
    if (halfId != null && halfProject != null) {
        val previous = entries.firstOrNull { it.workerId == halfId && it.projectId == halfProject && it.date == date }
        val settled = settlements.any { it.workerId == halfId && it.projectId == halfProject && date >= it.periodStart && date < it.periodEndExclusive }
        AlertDialog(onDismissRequest = { if (!saving) halfWorkerId = null }, containerColor = KhaataSheet,
            title = { Text("Half-day attendance") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(workers.firstOrNull { it.id == halfId }?.name ?: "Worker")
                KhaataFormField(halfAmount, { halfAmount = it }, "Half-day amount (PKR)", keyboardType = KeyboardType.Decimal)
                if (settled) Text("This change affects settled wages. A separate wage adjustment will be recorded; payments remain unchanged.")
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            } },
            confirmButton = { TextButton(enabled = !saving, onClick = {
                vm.save(halfId, halfProject, date, "Half-day", halfAmount, settled, previous?.status, previous?.halfDayMinor) { halfWorkerId = null }
            }) { Text(if (settled) "Confirm and save" else "Save") } },
            dismissButton = { TextButton(enabled = !saving, onClick = { halfWorkerId = null; vm.error.value = null }) { Text("Cancel") } })
    }
    if (reviewing && projectId != null) {
        val settled = changes.values.filter { c -> settlements.any { it.workerId == c.workerId && it.projectId == projectId && date >= it.periodStart && date < it.periodEndExclusive } }
        AlertDialog(onDismissRequest = { if (!saving) reviewing = false }, containerColor = KhaataSheet, title = { Text("Review settled attendance") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("These changes affect settled wages. Separate wage adjustments will be recorded; payments remain unchanged.")
                settled.forEach { change -> Text("${workers.firstOrNull { it.id == change.workerId }?.name ?: "Worker"}: ${change.expectedStatus ?: "Not marked"}${change.expectedHalf?.let { " (PKR ${moneyText(it)})" } ?: ""} → ${change.status}") }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            } },
            confirmButton = { TextButton(enabled = !saving, onClick = { vm.saveRoster(projectId!!, date, changes.values.toList(), true) { changes.clear(); reviewing = false } }) { Text("Confirm and save") } },
            dismissButton = { TextButton(enabled = !saving, onClick = { reviewing = false }) { Text("Cancel") } })
    }
}
