package com.example.khaata.feature.workers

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
    var editing by remember { mutableStateOf<WorkerEntity?>(null) }
    var formOpen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Workers", style = MaterialTheme.typography.headlineMedium)
        Button(onClick = { editing = null; formOpen = true }) { Text("Add worker") }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (workers.isEmpty()) Text("No workers yet.")
        workers.forEach { worker ->
            val assignment = assignments.firstOrNull { it.workerId == worker.id && it.endedAt == null }
            val projectName = projects.firstOrNull { it.id == assignment?.projectId }?.name ?: "Unassigned"
            Card(Modifier.fillMaxWidth().clickable { editing = worker; formOpen = true }) {
                Column(Modifier.padding(16.dp)) {
                    Text(worker.name, style = MaterialTheme.typography.titleMedium)
                    Text("${worker.trade} · PKR ${moneyText(worker.dailyRateMinor)} / day")
                    Text(if (worker.archived) "Archived" else projectName)
                    Text("Edit", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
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
            AlertDialog(onDismissRequest = { if (!saving) formOpen = false }, title = { Text(if (editing == null) "Add worker" else "Edit worker") }, text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true)
                    OutlinedTextField(trade, { trade = it }, label = { Text("Trade / skill") }, singleLine = true)
                    OutlinedTextField(rate, { rate = it }, label = { Text("Daily wage (PKR)") }, singleLine = true)
                    Row { Checkbox(archived, { archived = it; if (it) selected = null }); Text("Archived") }
                    if (!archived) {
                        Text("Project assignment", style = MaterialTheme.typography.titleSmall)
                        Row(Modifier.fillMaxWidth().clickable { selected = null }) { RadioButton(selected == null, onClick = { selected = null }); Text("Unassigned") }
                        projects.filter { it.status != "Archived" || it.id == selected }.forEach { project ->
                            Row(Modifier.fillMaxWidth().clickable { selected = project.id }) { RadioButton(selected == project.id, onClick = { selected = project.id }); Text(project.name) }
                        }
                    }
                    validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }, confirmButton = { TextButton(enabled = !saving, onClick = {
                val amount = try { parseMoney(rate) } catch (_: Exception) { null }
                if (name.isBlank() || amount == null) validation = "Enter a name and a valid daily wage."
                else vm.save(WorkerEntity(id = editing?.id ?: 0, name = name.trim(), phone = phone.trim(), trade = trade.trim(), dailyRateMinor = amount, archived = archived), if (archived) null else selected) { formOpen = false }
            }) { Text("Save") } }, dismissButton = { TextButton(enabled = !saving, onClick = { formOpen = false }) { Text("Cancel") } })
        }
    }
}

