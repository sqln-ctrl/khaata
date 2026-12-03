package com.example.khaata.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.khaata.feature.backup.BackupAction
import com.example.khaata.feature.backup.BackupViewModel
import com.example.khaata.feature.finance.FinanceViewModel
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.khaata.data.repository.FoundationRepository
import com.example.khaata.data.repository.ProjectRepository
import com.example.khaata.feature.lock.LockMode
import com.example.khaata.feature.lock.LockScreen
import com.example.khaata.feature.lock.LockViewModel
import com.example.khaata.feature.shell.KhaataShell
import com.example.khaata.feature.shell.ShellViewModel

@Composable
fun KhaataRoot(lockViewModel: LockViewModel, foundationRepository: FoundationRepository, projectRepository: ProjectRepository, workerRepository: com.example.khaata.data.repository.WorkerRepository, attendanceRepository: com.example.khaata.data.repository.AttendanceRepository, workerCashRepository: com.example.khaata.data.repository.WorkerCashRepository, wagePaymentAllocationRepository: com.example.khaata.data.repository.WagePaymentAllocationRepository, wageSettlementRepository: com.example.khaata.data.repository.WageSettlementRepository, backupRepository: com.example.khaata.data.repository.BackupRepository, financeRepository: com.example.khaata.data.repository.FinanceRepository, staffAccessRepository: com.example.khaata.data.repository.StaffAccessRepository,
    biometricAvailable: Boolean, biometricConfigured: Boolean, biometricMessage: String?,
    onBiometricSetup: () -> Unit, onBiometricDisable: () -> Unit, onBiometricUnlock: () -> Unit, onBiometricReset: () -> Unit) {
    val lockState by lockViewModel.state.collectAsStateWithLifecycle()
    val backupViewModel: BackupViewModel = viewModel(factory = viewModelFactory { initializer { BackupViewModel(backupRepository) } })
    val backupState by backupViewModel.state.collectAsStateWithLifecycle()
    val financeViewModel: FinanceViewModel = viewModel(factory = viewModelFactory { initializer { FinanceViewModel(financeRepository, projectRepository, workerRepository, attendanceRepository) } })
    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { financeViewModel.photoSelected(it) }
    val cameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { financeViewModel.cameraResult(it) }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { backupViewModel.selected(BackupAction.Export, it) }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { backupViewModel.selected(BackupAction.Restore, it) }
    LaunchedEffect(backupState.lastCompleted) {
        if (backupState.lastCompleted == BackupAction.Restore) {
            financeViewModel.draft.value = null
            financeViewModel.projectId.value = null
        }
        if (backupState.lastCompleted != null) backupViewModel.acknowledgeCompletion()
    }
    LaunchedEffect(lockState.mode, backupState.pending) {
        if (lockState.mode == LockMode.Unlocked && backupState.pending != null) backupViewModel.runPending()
    }
    if (lockState.mode == LockMode.Unlocked) {
        // The protected graph is absent while locked: Back and restored routes cannot bypass PIN.
        val shellViewModel: ShellViewModel = viewModel(factory = viewModelFactory {
            initializer { ShellViewModel(foundationRepository) }
        })
        val shellState by shellViewModel.state.collectAsStateWithLifecycle()
        KhaataShell(shellState, projectRepository, workerRepository, attendanceRepository, workerCashRepository, wagePaymentAllocationRepository, wageSettlementRepository, backupState, financeViewModel, onReceipt = { try { receiptPicker.launch("image/*") } catch (_: android.content.ActivityNotFoundException) { financeViewModel.error.value = "No photo picker is available." } }, onCamera = { financeViewModel.prepareCamera()?.let { uri -> try { cameraPicker.launch(uri) } catch (_: android.content.ActivityNotFoundException) { financeViewModel.cameraResult(false); financeViewModel.error.value = "No camera app is available." } } }, onExport = { exportPicker.launch("khaata-backup.zip") }, onRestore = { restorePicker.launch(arrayOf("application/zip", "application/octet-stream")) }, onClearBackup = backupViewModel::clearMessage, onRetry = shellViewModel::initialize, onLock = lockViewModel::lock, biometricAvailable = biometricAvailable, biometricConfigured = biometricConfigured, biometricMessage = biometricMessage, onBiometricSetup = onBiometricSetup, onBiometricDisable = onBiometricDisable, foundationRepository = foundationRepository, staffAccessRepository = staffAccessRepository, onChangePin = lockViewModel::beginPinChange)
    } else {
        LockScreen(lockState, lockViewModel::digit, lockViewModel::backspace,
            lockViewModel::submit, lockViewModel::startOver, lockViewModel::lock, biometricConfigured, biometricMessage, onBiometricUnlock, onBiometricReset)
    }
}
