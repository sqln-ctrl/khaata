package com.example.khaata.feature.finance

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khaata.core.designsystem.*
import com.example.khaata.feature.projects.moneyText
import com.example.khaata.feature.projects.validDate
import java.io.File

@Composable
fun FinanceScreen(vm: FinanceViewModel, onReceipt: () -> Unit, onCamera: () -> Unit) {
    val projects by vm.projects.collectAsStateWithLifecycle()
    val workers by vm.workers.collectAsStateWithLifecycle()
    val attendance by vm.attendance.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val photos by vm.photos.collectAsStateWithLifecycle()
    val postings by vm.postings.collectAsStateWithLifecycle()
    val projectId by vm.projectId.collectAsStateWithLifecycle()
    val draft by vm.draft.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var kind by rememberSaveable { mutableStateOf("All") }
    var start by rememberSaveable { mutableStateOf("") }
    var end by rememberSaveable { mutableStateOf("") }
    var confirmPost by remember { mutableStateOf<LaborPreview?>(null) }
    var viewingPhoto by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KhaataPageHeader("Expenses & payments", "Manage costs and client payments by project.")
        KhaataSectionCard("Project") { if (projects.isEmpty()) Text("No projects available.", color = KhaataSecondaryText); projects.forEach { project -> KhaataChoiceRow(project.name, projectId == project.id) { vm.projectId.value = project.id } } }
        val selected = projectId
        if (selected != null) {
            KhaataPrimaryButton("Add expense", onClick = { vm.add("Expense") }, modifier = Modifier.fillMaxWidth())
            KhaataSecondaryButton("Record client payment", onClick = { vm.add("Client payment") }, modifier = Modifier.fillMaxWidth())
            val balance = remember(selected, projects, transactions) { try { vm.clientBalance(selected) } catch (_: ArithmeticException) { null } }
            if (balance != null) KhaataSectionCard("Client balance") { KhaataInfoRow("Contract value minus payments", "PKR ${moneyText(balance)}", emphasized = true) }
            KhaataSectionCard("Transaction filters") {
                KhaataFormField(start, { start = it }, "From date (YYYY-MM-DD)")
                KhaataFormField(end, { end = it }, "To date (YYYY-MM-DD)")
                listOf("All", "Expense", "Client payment").forEach { choice -> KhaataChoiceRow(choice, kind == choice) { kind = choice } }
            }
            if (!validDate(start) || !validDate(end) || (start.isNotBlank() && end.isNotBlank() && start > end)) {
                Text("Enter a valid date range.", color = MaterialTheme.colorScheme.error)
            } else {
                val visible = transactions.filter { it.projectId == selected && (kind == "All" || it.kind == kind) && (start.isBlank() || it.date >= start) && (end.isBlank() || it.date <= end) }
                KhaataSectionCard("Transactions") {
                    if (visible.isEmpty()) Text("No transactions found.", color = KhaataSecondaryText)
                    visible.forEach { item ->
                        HorizontalDivider(color = KhaataBorder)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(item.kind, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = KhaataDeepGreen)
                            Text("PKR ${moneyText(item.amountMinor)}", modifier = Modifier.weight(1f), textAlign = TextAlign.End, style = MaterialTheme.typography.titleSmall, color = KhaataInk)
                        }
                        Text(item.date, style = MaterialTheme.typography.labelMedium, color = KhaataSecondaryText)
                        KhaataInfoRow("Category", item.category)
                        KhaataInfoRow("Reference", item.reference)
                        KhaataInfoRow("Description / notes", item.notes)
                        photos.filter { it.transactionId == item.id }.forEachIndexed { index, photo ->
                            Text("Receipt ${index + 1}", style = MaterialTheme.typography.bodySmall, color = KhaataSecondaryText)
                            KhaataSecondaryButton("View receipt", onClick = { viewingPhoto = photo.fileName })
                        }
                        KhaataSecondaryButton("Edit", enabled = !saving, onClick = { vm.edit(item) })
                    }
                }
            }
            val previews = remember(selected, workers, attendance, postings) { try { vm.previews(selected) } catch (_: Exception) { null } }
            KhaataSectionCard("Labor costs") {
                Text("Post earned wages when you choose. Wage payments and advances do not add costs.", style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
                if (previews == null) Text("Could not calculate labor costs.", color = MaterialTheme.colorScheme.error)
                else if (previews.none { it.unposted != 0L }) Text("No unposted labor costs.", color = KhaataSecondaryText)
                else previews.filter { it.unposted != 0L }.forEach { preview ->
                    HorizontalDivider(color = KhaataBorder)
                    Text(preview.workerName, style = MaterialTheme.typography.titleSmall, color = KhaataDeepGreen)
                    Text("${preview.start} to ${preview.end} (end exclusive)", style = MaterialTheme.typography.bodySmall, color = KhaataSecondaryText)
                    KhaataInfoRow("Earned", "PKR ${moneyText(preview.earned)}")
                    KhaataInfoRow("Posted", "PKR ${moneyText(preview.posted)}")
                    KhaataInfoRow("Unposted", "PKR ${moneyText(preview.unposted)}", emphasized = true)
                    KhaataSecondaryButton("Post labor cost", enabled = !saving, onClick = { confirmPost = preview })
                }
                val posted = postings.filter { it.projectId == selected && (kind == "All" || kind == "Expense") && validDate(start) && validDate(end) && (start.isBlank() || it.postedDate >= start) && (end.isBlank() || it.postedDate <= end) && (start.isBlank() || end.isBlank() || start <= end) }
                if (posted.isNotEmpty()) {
                    HorizontalDivider(color = KhaataBorder)
                    Text("Posting history", style = MaterialTheme.typography.titleSmall, color = KhaataDeepGreen)
                    posted.forEach { entry ->
                        val name = workers.firstOrNull { it.id == entry.workerId }?.name ?: "Worker"
                        KhaataInfoRow("${entry.postedDate} ? $name ? week ${entry.periodStart}", "PKR ${moneyText(entry.amountMinor)}")
                    }
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
    val item = draft
    if (item != null) AlertDialog(onDismissRequest = { if (!saving) vm.draft.value = null }, containerColor = com.example.khaata.core.designsystem.KhaataSheet,
        title = { KhaataPageHeader(if (item.id == 0L) "Add ${item.kind.lowercase()}" else "Edit ${item.kind.lowercase()}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KhaataFormField(item.amount, { text -> vm.update { it.copy(amount = text) } }, "Amount (PKR)", keyboardType = KeyboardType.Decimal)
                KhaataFormField(item.date, { text -> vm.update { it.copy(date = text) } }, "Date (YYYY-MM-DD)")
                if (item.kind == "Expense") KhaataFormField(item.category, { text -> vm.update { it.copy(category = text) } }, "Category")
                else KhaataFormField(item.reference, { text -> vm.update { it.copy(reference = text) } }, "Installment / reference")
                KhaataFormField(item.notes, { text -> vm.update { it.copy(notes = text) } }, if (item.kind == "Expense") "Description" else "Notes")
                Text("Receipt photos", style = MaterialTheme.typography.titleSmall, color = KhaataDeepGreen)
                photos.filter { it.transactionId == item.id && it.id !in item.removedPhotoIds }.forEachIndexed { index, photo ->
                    Text("Receipt ${index + 1}", style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
                    KhaataSecondaryButton("View receipt", onClick = { viewingPhoto = photo.fileName })
                    KhaataSecondaryButton("Remove receipt", onClick = { vm.update { it.copy(removedPhotoIds = it.removedPhotoIds + photo.id) } })
                }
                item.newPhotos.forEachIndexed { index, uri ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("New photo ${index + 1}", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { vm.update { it.copy(newPhotos = it.newPhotos.filterIndexed { i, _ -> i != index }) } }) { Text("Remove") }
                    }
                }
                KhaataSecondaryButton("Take photo", enabled = !saving, onClick = onCamera, modifier = Modifier.fillMaxWidth())
                KhaataSecondaryButton("Choose photo", enabled = !saving, onClick = onReceipt, modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }, confirmButton = { KhaataPrimaryButton("Save", enabled = !saving, onClick = vm::save) },
        dismissButton = { KhaataSecondaryButton("Cancel", enabled = !saving, onClick = { vm.draft.value = null }) })
    confirmPost?.let { preview ->
        AlertDialog(onDismissRequest = { if (!saving) confirmPost = null }, containerColor = KhaataSheet, title = { Text("Post labor cost?") },
            text = { Text("${preview.workerName}\n${preview.start} to ${preview.end} (end exclusive)\nPost PKR ${moneyText(preview.unposted)} to this project.") },
            confirmButton = { TextButton(enabled = !saving, onClick = { projectId?.let { vm.post(it, preview.workerId, preview.start, preview.unposted) }; confirmPost = null }) { Text("Post") } },
            dismissButton = { TextButton(enabled = !saving, onClick = { confirmPost = null }) { Text("Cancel") } })
    }
    viewingPhoto?.let { name -> AlertDialog(onDismissRequest = { viewingPhoto = null }, containerColor = KhaataSheet, title = { Text("Receipt") }, text = { ReceiptThumbnail(vm.photoFile(name)) }, confirmButton = { TextButton(onClick = { viewingPhoto = null }) { Text("Close") } }) }
}

@Composable
private fun ReceiptThumbnail(file: File) {
    val bitmap = remember(file.path) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1200) sample *= 2
        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
    if (bitmap == null) Text("Photo unavailable", color = MaterialTheme.colorScheme.error)
    else Image(bitmap.asImageBitmap(), contentDescription = "Receipt photo", modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp))
}
