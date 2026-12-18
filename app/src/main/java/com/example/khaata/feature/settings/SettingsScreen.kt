package com.example.khaata.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.khaata.core.security.PinPolicy
import com.example.khaata.data.repository.StaffAccessRepository
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khaata.core.designsystem.*
import com.example.khaata.data.repository.FoundationRepository
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(repository: FoundationRepository, staffRepository: StaffAccessRepository, onChangePin: () -> Unit, onLock: () -> Unit, biometricAvailable: Boolean, biometricConfigured: Boolean, biometricMessage: String?, onBiometricSetup: () -> Unit, onBiometricDisable: () -> Unit, onBackup: () -> Unit) {
    val owner by remember(repository) { repository.observeOwner() }.collectAsStateWithLifecycle(initialValue = null)
    val staff by remember(staffRepository) { staffRepository.observe() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var staffName by remember { mutableStateOf("") }
    var staffPin by remember { mutableStateOf("") }
    var staffPinConfirm by remember { mutableStateOf("") }
    var addingStaff by remember { mutableStateOf(false) }
    var removeStaffId by remember { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var business by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KhaataPageHeader("Settings", "Manage your details and app security.")
        KhaataSectionCard("Owner details") {
            if (editing) {
                KhaataFormField(name, { name = it }, "Name")
                KhaataFormField(business, { business = it }, "Business name")
                KhaataFormField(phone, { phone = it }, "Phone")
                KhaataPrimaryButton("Save details", enabled = !saving, onClick = {
                    saving = true; message = null
                    scope.launch {
                        try { repository.updateOwner(name, business, phone); editing = false; message = "Details saved." }
                        catch (_: Exception) { message = "Could not save owner details." }
                        finally { saving = false }
                    }
                }, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = { editing = false }, enabled = !saving) { Text("Cancel") }
            } else {
                KhaataInfoRow("Name", owner?.ownerName?.ifBlank { "Not set" } ?: "Not set")
                KhaataInfoRow("Business", owner?.businessName?.ifBlank { "Not set" } ?: "Not set")
                KhaataInfoRow("Phone", owner?.ownerPhone?.ifBlank { "Not set" } ?: "Not set")
                KhaataSecondaryButton("Edit details", enabled = owner != null, onClick = { name = owner?.ownerName.orEmpty(); business = owner?.businessName.orEmpty(); phone = owner?.ownerPhone.orEmpty(); editing = true; message = null }, modifier = Modifier.fillMaxWidth())
            }
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        KhaataSectionCard("Staff access") {
            Text("Each staff member can unlock with their own PIN and has full access, including settings.", style = MaterialTheme.typography.bodySmall)
            Text("Staff PINs stay on this device and are not included in backups.", style = MaterialTheme.typography.bodySmall, color = KhaataSecondaryText)
            if (staff.isEmpty()) Text("No staff added yet.", color = KhaataSecondaryText)
            staff.forEach { member ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(member.name, modifier = Modifier.weight(1f))
                    TextButton(onClick = { removeStaffId = member.id }) { Text("Remove") }
                }
            }
            if (addingStaff) {
                KhaataFormField(staffName, { staffName = it }, "Staff name")
                OutlinedTextField(staffPin, { if (it.length <= PinPolicy.MAX_LENGTH && it.all(Char::isDigit)) staffPin = it }, label = { Text("Staff PIN") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                OutlinedTextField(staffPinConfirm, { if (it.length <= PinPolicy.MAX_LENGTH && it.all(Char::isDigit)) staffPinConfirm = it }, label = { Text("Confirm PIN") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                KhaataPrimaryButton("Add staff", enabled = !saving, onClick = {
                    if (staffName.isBlank() || !PinPolicy.isValid(staffPin.toCharArray()) || staffPin != staffPinConfirm) message = "Enter a name and matching 4-digit PINs."
                    else {
                        val pin = staffPin.toCharArray(); staffPin = ""; staffPinConfirm = ""; saving = true; message = null
                        scope.launch {
                            try { staffRepository.add(staffName, pin); staffName = ""; addingStaff = false; message = "Staff access added." }
                            catch (_: com.example.khaata.data.repository.PinAlreadyUsedException) { message = "That PIN is already in use. Choose a different PIN." }
                            catch (_: Exception) { message = "Could not add staff access." }
                            finally { pin.fill('\u0000'); saving = false }
                        }
                    }
                }, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = { addingStaff = false; staffPin = ""; staffPinConfirm = ""; message = null }) { Text("Cancel") }
            } else KhaataSecondaryButton("Add staff", onClick = { addingStaff = true; message = null }, modifier = Modifier.fillMaxWidth())
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        KhaataSectionCard("Data") {
            KhaataSecondaryButton("Backup & restore", onClick = onBackup, modifier = Modifier.fillMaxWidth())
        }
        KhaataSectionCard("Security") {
            KhaataSecondaryButton("Change PIN", onClick = onChangePin, modifier = Modifier.fillMaxWidth())
            if (biometricAvailable) {
                Text(if (biometricConfigured) "Biometric access enabled" else "Biometric access disabled")
                KhaataSecondaryButton(if (biometricConfigured) "Disable biometric access" else "Enable biometric access", onClick = if (biometricConfigured) onBiometricDisable else onBiometricSetup, modifier = Modifier.fillMaxWidth())
                biometricMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
            KhaataSecondaryButton("Lock app", onClick = onLock, modifier = Modifier.fillMaxWidth())
        }
    }
    if (removeStaffId != null) AlertDialog(onDismissRequest = { removeStaffId = null }, containerColor = KhaataSheet, title = { Text("Remove staff access?") }, text = { Text("This staff PIN will no longer unlock SiteOS.") }, confirmButton = { TextButton(onClick = {
        val id = removeStaffId
        removeStaffId = null
        if (id != null) scope.launch { try { staffRepository.remove(id); message = "Staff access removed." } catch (_: Exception) { message = "Could not remove staff access." } }
    }) { Text("Remove") } }, dismissButton = { TextButton(onClick = { removeStaffId = null }) { Text("Cancel") } })

}

