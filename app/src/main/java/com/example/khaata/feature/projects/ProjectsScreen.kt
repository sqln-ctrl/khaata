package com.example.khaata.feature.projects

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.example.khaata.core.designsystem.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.khaata.core.database.ProjectEntity
import com.example.khaata.data.repository.ProjectRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ProjectsScreen(repository: ProjectRepository, openProjectId: Long? = null, onProjectOpened: () -> Unit = {}) {
    val vm: ProjectViewModel = viewModel(factory = viewModelFactory { initializer { ProjectViewModel(repository) } })
    val projects by vm.projects.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<ProjectEntity?>(null) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var viewingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var showArchived by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openProjectId) {
        if (openProjectId != null) {
            creating = false; editingId = null; viewingId = openProjectId
            onProjectOpened()
        }
    }
    val selected = projects.find { it.id == (editingId ?: viewingId) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
        message?.let { Text(it, color = KhaataActionGreen) }
        when {
            creating || editingId != null -> {
                if (creating || selected != null) ProjectForm(selected.takeUnless { creating }, saving,
                    onCancel = { creating = false; editingId = null; vm.error.value = null },
                    onSave = { project -> vm.save(project) { creating = false; editingId = null; viewingId = project.id.takeIf { it != 0L } } })
            }
            viewingId != null && selected != null -> {
                val project = selected
                KhaataPageHeader(project.name, "Project information")
                KhaataStatusBadge(project.status)
                KhaataSectionCard("Project overview") {
                    KhaataInfoRow("Project name", project.name, emphasized = true)
                    KhaataInfoRow("Location", project.location)
                    KhaataInfoRow("Construction stage", project.currentStage.ifBlank { "Not set" })
                    KhaataInfoRow("Completion", "${project.progressPercent}%")
                }
                if (project.clientName.isNotBlank() || project.clientContact.isNotBlank()) {
                    KhaataSectionCard("Client details") {
                        KhaataInfoRow("Client", project.clientName)
                        KhaataInfoRow("Client contact", project.clientContact)
                    }
                }
                if (project.budgetMinor != null || project.contractMinor != null) {
                    KhaataSectionCard("Financial details") {
                        KhaataInfoRow("Expense budget (PKR)", moneyText(project.budgetMinor), emphasized = true)
                        KhaataInfoRow("Contract value (PKR)", moneyText(project.contractMinor), emphasized = true)
                    }
                }
                if (project.startDate.isNotBlank() || project.endDate.isNotBlank()) {
                    KhaataSectionCard("Timeline") {
                        KhaataInfoRow("Start date", project.startDate)
                        KhaataInfoRow("End date", project.endDate)
                    }
                }
                if (project.description.isNotBlank() || project.notes.isNotBlank()) {
                    KhaataSectionCard("Description & notes") {
                        KhaataInfoRow("Description", project.description)
                        KhaataInfoRow("Notes", project.notes)
                    }
                }
                KhaataSectionCard("Project photos") { ProjectPhotos(project.id, repository, vm::addPhoto, saving, vm::deletePhoto) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KhaataPrimaryButton("Edit", onClick = { editingId = project.id }, modifier = Modifier.weight(1f))
                    if (project.status == "Completed") KhaataSecondaryButton("Archive", enabled = !saving, onClick = { vm.save(project.copy(status = "Archived")) {} })
                    KhaataSecondaryButton("Back", onClick = { viewingId = null })
                }
            }
            else -> {
                KhaataPageHeader("Projects", "Manage each site separately.")
                Spacer(Modifier.height(4.dp))
                KhaataSearchField(query, { query = it })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = !showArchived, onClick = { showArchived = false }, label = { Text("Current") },
                        shape = RoundedCornerShape(12.dp), colors = FilterChipDefaults.filterChipColors(selectedContainerColor = KhaataPaleGreen, selectedLabelColor = KhaataDeepGreen),
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = !showArchived, borderColor = KhaataBorder, selectedBorderColor = KhaataOrange))
                    FilterChip(selected = showArchived, onClick = { showArchived = true }, label = { Text("Archived") },
                        shape = RoundedCornerShape(12.dp), colors = FilterChipDefaults.filterChipColors(selectedContainerColor = KhaataPaleGreen, selectedLabelColor = KhaataDeepGreen),
                        border = FilterChipDefaults.filterChipBorder(enabled = true, selected = showArchived, borderColor = KhaataBorder, selectedBorderColor = KhaataOrange))
                }
                KhaataPrimaryButton("+  Add project", onClick = { creating = true }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                val filtered = projects.filter { (it.status == "Archived") == showArchived && (it.name.contains(query, true) || it.location.contains(query, true) || it.clientName.contains(query, true)) }
                if (filtered.isEmpty()) Text("No projects found.", color = KhaataSecondaryText, style = MaterialTheme.typography.bodyMedium)
                filtered.forEach { project ->
                    Surface(onClick = { viewingId = project.id }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                        color = com.example.khaata.core.designsystem.KhaataSheet, border = BorderStroke(1.dp, KhaataBorder)) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(12.dp), color = KhaataPaleGreen, modifier = Modifier.size(48.dp).clearAndSetSemantics {}) {
                                Box(contentAlignment = Alignment.Center) { Text(project.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = KhaataDeepGreen) }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(project.name, style = MaterialTheme.typography.titleMedium, color = KhaataInk)
                                if (project.location.isNotBlank()) Text(project.location, style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
                            }
                            KhaataStatusBadge(project.status)
                            DeleteIconButton("Delete project ${project.name}", enabled = !saving) { deleting = project }
                        }
                    }
                }
            }
        }
    }
    deleting?.let { project ->
        DeleteConfirmationDialog("Delete project?", "Delete ${project.name}? This cannot be undone. Projects with linked records or photos cannot be deleted.",
            enabled = !saving, onCancel = { deleting = null }, onDelete = { vm.delete(project) { deleting = null } })
    }
}

@Composable
private fun ProjectForm(original: ProjectEntity?, saving: Boolean, onCancel: () -> Unit, onSave: (ProjectEntity) -> Unit) {
    var name by rememberSaveable(original?.id) { mutableStateOf(original?.name ?: "") }
    var location by rememberSaveable(original?.id) { mutableStateOf(original?.location ?: "") }
    var client by rememberSaveable(original?.id) { mutableStateOf(original?.clientName ?: "") }
    var contact by rememberSaveable(original?.id) { mutableStateOf(original?.clientContact ?: "") }
    var budget by rememberSaveable(original?.id) { mutableStateOf(moneyText(original?.budgetMinor)) }
    var contract by rememberSaveable(original?.id) { mutableStateOf(moneyText(original?.contractMinor)) }
    var start by rememberSaveable(original?.id) { mutableStateOf(original?.startDate ?: "") }
    var end by rememberSaveable(original?.id) { mutableStateOf(original?.endDate ?: "") }
    var description by rememberSaveable(original?.id) { mutableStateOf(original?.description ?: "") }
    var notes by rememberSaveable(original?.id) { mutableStateOf(original?.notes ?: "") }
    var status by rememberSaveable(original?.id) { mutableStateOf(original?.status ?: "Pending") }
    var progress by rememberSaveable(original?.id) { mutableStateOf((original?.progressPercent ?: 0).toString()) }
    var stage by rememberSaveable(original?.id) { mutableStateOf(original?.currentStage ?: "") }
    var validation by rememberSaveable { mutableStateOf<String?>(null) }
    Text(if (original == null) "Add project" else "Edit project", style = MaterialTheme.typography.headlineMedium)
    @Composable fun Field(label: String, value: String, change: (String) -> Unit, keyboard: KeyboardType = KeyboardType.Text) {
        OutlinedTextField(value, change, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = keyboard), shape = RoundedCornerShape(10.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = KhaataOrange, unfocusedBorderColor = KhaataBorder, focusedContainerColor = KhaataSheet, unfocusedContainerColor = KhaataSheet))
    }
    Field("Project name *", name, { name = it }); Field("Site location", location, { location = it })
    Field("Client name", client, { client = it }); Field("Client contact", contact, { contact = it }, KeyboardType.Phone)
    Field("Expense budget (PKR)", budget, { budget = it }, KeyboardType.Decimal)
    Field("Contract value (PKR)", contract, { contract = it }, KeyboardType.Decimal)
    Field("Start date (YYYY-MM-DD)", start, { start = it }); Field("End date (YYYY-MM-DD)", end, { end = it })
    Field("Description", description, { description = it }); Field("Notes", notes, { notes = it })
    Field("Completion (%)", progress, { progress = it }, KeyboardType.Number)
    Text("Construction stage", style = MaterialTheme.typography.labelLarge)
    listOf("", "Foundation", "Structure", "Finishing").forEach { choice ->
        Row(Modifier.fillMaxWidth().clickable { stage = choice }, verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = stage == choice, onClick = { stage = choice }, colors = RadioButtonDefaults.colors(selectedColor = KhaataOrange)); Text(choice.ifBlank { "Not set" })
        }
    }
    Text("Status", style = MaterialTheme.typography.labelLarge)
    // Archiving is a separate action after completion, and archived projects stay archived when edited.
    if (status == "Archived") Text("Archived") else listOf("Pending", "Ongoing", "Completed").forEach { choice ->
        Row(Modifier.fillMaxWidth().clickable { status = choice }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RadioButton(selected = status == choice, onClick = { status = choice }, colors = RadioButtonDefaults.colors(selectedColor = KhaataOrange)); Text(choice, modifier = Modifier.padding(top = 12.dp))
        }
    }
    validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(enabled = !saving, colors = ButtonDefaults.buttonColors(containerColor = KhaataOrange, contentColor = OnPrimary), onClick = {
            try {
                require(name.isNotBlank()) { "Enter a project name." }
                require(validDate(start) && validDate(end)) { "Enter valid dates in YYYY-MM-DD format." }
                val budgetValue = parseMoney(budget); val contractValue = parseMoney(contract)
                val percent = progress.toIntOrNull()
                require(percent != null && percent in 0..100) { "Enter a completion percentage from 0 to 100." }
                onSave(ProjectEntity(id = original?.id ?: 0, name = name.trim(), location = location.trim(), clientName = client.trim(), clientContact = contact.trim(), budgetMinor = budgetValue, contractMinor = contractValue, startDate = start, endDate = end, description = description.trim(), notes = notes.trim(), status = status, progressPercent = percent, currentStage = stage))
            } catch (e: IllegalArgumentException) { validation = e.message ?: "Enter valid amounts with up to two decimal places." }
              catch (_: ArithmeticException) { validation = "Amount is too large." }
        }) { Text("Save") }
        TextButton(enabled = !saving, onClick = onCancel) { Text("Cancel") }
    }
}

@Composable
private fun ProjectPhotos(projectId: Long, repository: ProjectRepository, addPhoto: (Long, android.net.Uri) -> Unit, saving: Boolean, deletePhoto: (Long, () -> Unit) -> Unit) {
    val photos by remember(projectId) { repository.observePhotos(projectId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var deletingId by remember { mutableStateOf<Long?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) addPhoto(projectId, uri) }
    KhaataSecondaryButton("Add photo", onClick = { picker.launch("image/*") })
    photos.forEach { photo ->
        val photoResult by produceState<Pair<Boolean, android.graphics.Bitmap?>>(false to null, photo.id, photo.fileName) {
            val bitmap = withContext(Dispatchers.IO) {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(repository.photoFile(photo.fileName).path, options)
                var sample = 1
                while (options.outWidth / sample > 1200 || options.outHeight / sample > 1200) sample *= 2
                BitmapFactory.decodeFile(repository.photoFile(photo.fileName).path, BitmapFactory.Options().apply { inSampleSize = sample })
            }
            value = true to bitmap
        }
        photoResult.second?.let { Image(it.asImageBitmap(), contentDescription = "Project photo", modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) }
        if (photoResult.first && photoResult.second == null) Text("Photo unavailable", color = MaterialTheme.colorScheme.error)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            DeleteIconButton("Delete project photo", enabled = !saving) { deletingId = photo.id }
        }
    }
    deletingId?.let { id ->
        DeleteConfirmationDialog("Delete photo?", "Delete this project photo? This cannot be undone.",
            enabled = !saving, onCancel = { deletingId = null }, onDelete = { deletePhoto(id) { deletingId = null } })
    }
}
