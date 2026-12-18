package com.example.khaata.feature.workers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import com.example.khaata.core.database.WorkerEntity
import com.example.khaata.data.repository.*
import com.example.khaata.feature.projects.moneyText
import com.example.khaata.feature.projects.parseMoney

@Composable
fun WorkersScreen(repository: WorkerRepository, projectsRepository: ProjectRepository) {
    val vm: WorkerViewModel = viewModel(factory = viewModelFactory { initializer { WorkerViewModel(repository, projectsRepository) } })
    val workers by vm.workers.collectAsStateWithLifecycle()
    val assignments by vm.assignments.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<WorkerEntity?>(null) }
    var editing by remember { mutableStateOf<WorkerEntity?>(null) }
    var formOpen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KhaataPageHeader("Workers", "Manage your team and project assignments.")
        Spacer(Modifier.height(4.dp))
        KhaataPrimaryButton("+  Add worker", onClick = { editing = null; formOpen = true }, modifier = Modifier.fillMaxWidth())
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        message?.let { Text(it, color = KhaataActionGreen) }
        if (workers.isEmpty()) Text("No workers yet.", color = KhaataSecondaryText, style = MaterialTheme.typography.bodyMedium)
        workers.forEach { worker ->
            val assignment = assignments.firstOrNull { it.workerId == worker.id && it.endedAt == null }
            val projectName = projects.firstOrNull { it.id == assignment?.projectId }?.name ?: "Unassigned"
            Surface(onClick = { editing = worker; formOpen = true }, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp), color = com.example.khaata.core.designsystem.KhaataSheet, border = BorderStroke(1.dp, KhaataBorder)) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(12.dp), color = KhaataPaleGreen,
                        modifier = Modifier.size(48.dp).clearAndSetSemantics {}) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(worker.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = KhaataDeepGreen)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(worker.name, style = MaterialTheme.typography.titleMedium, color = KhaataInk)
                        Text("Skill: ${worker.trade.ifBlank { "Not specified" }}", style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
                        Text("Wage: PKR ${moneyText(worker.dailyRateMinor)} / day", style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
                        Text("Project: $projectName", style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
                        if (worker.archived) Text("Archived", style = MaterialTheme.typography.bodySmall, color = KhaataSecondaryText)
                    }
                    Text("Edit", style = MaterialTheme.typography.labelLarge, color = KhaataActionGreen)
                    DeleteIconButton("Delete worker ${worker.name}", enabled = !saving) { deleting = worker }
                }
            }
        }
    }
    deleting?.let { worker ->
        DeleteConfirmationDialog("Delete worker?", "Delete ${worker.name}? This cannot be undone. Workers with project or labor history must be archived instead.",
            enabled = !saving, onCancel = { deleting = null }, onDelete = { vm.delete(worker) { deleting = null } })
    }
    if (formOpen) {
        key(editing?.id) {
            var name by remember { mutableStateOf(editing?.name ?: "") }
            var phone by remember { mutableStateOf(editing?.phone ?: "") }
            var trade by remember { mutableStateOf(editing?.trade ?: "") }
            var rate by remember { mutableStateOf(moneyText(editing?.dailyRateMinor)) }
            var archived by remember { mutableStateOf(editing?.archived ?: false) }
            var selected by remember { mutableStateOf(assignments.firstOrNull { it.workerId == editing?.id && it.endedAt == null }?.projectId) }
            var validation by remember { mutableStateOf<String?>(null) }
            AlertDialog(
                onDismissRequest = { if (!saving) formOpen = false },
                containerColor = com.example.khaata.core.designsystem.KhaataSheet,
                shape = RoundedCornerShape(12.dp),
                title = { KhaataPageHeader(if (editing == null) "Add worker" else "Edit worker", "Worker details and assignment") },
                text = {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        KhaataFormField(name, { name = it }, "Name")
                        KhaataFormField(phone, { phone = it }, "Phone", keyboardType = KeyboardType.Phone)
                        KhaataFormField(trade, { trade = it }, "Trade / skill")
                        KhaataFormField(rate, { rate = it }, "Daily wage (PKR)", keyboardType = KeyboardType.Decimal)
                        Surface(shape = RoundedCornerShape(12.dp), color = KhaataBackground, border = BorderStroke(1.dp, KhaataBorder),
                            modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().toggleable(value = archived, role = Role.Checkbox, onValueChange = { archived = it; if (it) selected = null }).heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(archived, onCheckedChange = null)
                                Column(Modifier.padding(start = 4.dp)) {
                                    Text("Archived", style = MaterialTheme.typography.titleSmall, color = KhaataInk)
                                }
                            }
                        }
                        if (!archived) {
                            Spacer(Modifier.height(2.dp))
                            Text("Project assignment", style = MaterialTheme.typography.titleSmall, color = KhaataDeepGreen)
                            Text("Select one project or leave unassigned.", style = MaterialTheme.typography.bodySmall, color = KhaataSecondaryText)
                            @Composable fun AssignmentOption(label: String, isSelected: Boolean, onSelect: () -> Unit) {
                                Surface(modifier = Modifier.fillMaxWidth().selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect), shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) KhaataPaleGreen else com.example.khaata.core.designsystem.KhaataSheet,
                                    border = BorderStroke(1.dp, if (isSelected) KhaataActionGreen else KhaataBorder)) {
                                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 8.dp, end = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(selected = isSelected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = KhaataOrange))
                                        Text(label, style = MaterialTheme.typography.bodyMedium, color = KhaataInk)
                                    }
                                }
                            }
                            AssignmentOption("Unassigned", selected == null) { selected = null }
                            projects.filter { it.status != "Archived" || it.id == selected }.forEach { project ->
                                AssignmentOption(project.name, selected == project.id) { selected = project.id }
                            }
                        }
                        validation?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                },
                confirmButton = {
                    KhaataPrimaryButton("Save", enabled = !saving, onClick = {
                        val amount = try { parseMoney(rate) } catch (_: Exception) { null }
                        if (name.isBlank() || amount == null) validation = "Enter a name and a valid daily wage."
                        else vm.save(WorkerEntity(id = editing?.id ?: 0, name = name.trim(), phone = phone.trim(), trade = trade.trim(), dailyRateMinor = amount, archived = archived), if (archived) null else selected) { formOpen = false }
                    })
                },
                dismissButton = { KhaataSecondaryButton("Cancel", enabled = !saving, onClick = { formOpen = false }) },
            )
        }
    }
}

