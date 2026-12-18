package com.example.khaata.feature.backup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.khaata.core.designsystem.*

@Composable
fun BackupScreen(state: BackupState, onExport: () -> Unit, onRestore: () -> Unit, onClear: () -> Unit) {
    var confirmExport by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KhaataPageHeader("Backup & restore", "Save or recover your records on this device.")
        KhaataSectionCard("Manual backup") {
            Text("The backup includes your project and worker records, attendance, wage history, expenses, client payments and linked photos.", style = MaterialTheme.typography.bodyMedium)
            Text("The backup is not encrypted or password-protected. Anyone with the file can read your records.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            KhaataPrimaryButton("Create backup", onClick = { confirmExport = true }, enabled = !state.busy, modifier = Modifier.fillMaxWidth())
        }
        KhaataSectionCard("Restore backup") {
            Text("Choose a compatible SiteOS backup. Restoring replaces the current records and photos.", style = MaterialTheme.typography.bodyMedium)
            Text("Your current app PIN stays the same.", style = MaterialTheme.typography.bodyMedium, color = KhaataSecondaryText)
            KhaataSecondaryButton("Restore backup", onClick = { confirmRestore = true }, enabled = !state.busy, modifier = Modifier.fillMaxWidth())
        }
        if (state.busy) { CircularProgressIndicator(); Text("Please wait…") }
        state.message?.let { Text(it, color = if (state.error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary); TextButton(onClick = onClear) { Text("Dismiss") } }
    }
    if (confirmExport) AlertDialog(onDismissRequest = { confirmExport = false }, containerColor = KhaataSheet, title = { Text("Unencrypted backup") }, text = { Text("Anyone with this file can read your records and photos. Save it somewhere you trust.") }, confirmButton = { TextButton(onClick = { confirmExport = false; onExport() }) { Text("Continue") } }, dismissButton = { TextButton(onClick = { confirmExport = false }) { Text("Cancel") } })
    if (confirmRestore) AlertDialog(onDismissRequest = { confirmRestore = false }, containerColor = KhaataSheet, title = { Text("Restore backup?") }, text = { Text("Current records will be replaced after the selected backup is validated. Your current app PIN will remain unchanged.") }, confirmButton = { TextButton(onClick = { confirmRestore = false; onRestore() }) { Text("Choose backup") } }, dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Cancel") } })
}
