package com.example.khaata.app

import androidx.compose.runtime.Composable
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
fun KhaataRoot(lockViewModel: LockViewModel, foundationRepository: FoundationRepository, projectRepository: ProjectRepository, workerRepository: com.example.khaata.data.repository.WorkerRepository, attendanceRepository: com.example.khaata.data.repository.AttendanceRepository, workerCashRepository: com.example.khaata.data.repository.WorkerCashRepository, wagePaymentAllocationRepository: com.example.khaata.data.repository.WagePaymentAllocationRepository, wageSettlementRepository: com.example.khaata.data.repository.WageSettlementRepository) {
    val lockState by lockViewModel.state.collectAsStateWithLifecycle()
    if (lockState.mode == LockMode.Unlocked) {
        // The protected graph is absent while locked: Back and restored routes cannot bypass PIN.
        val shellViewModel: ShellViewModel = viewModel(factory = viewModelFactory {
            initializer { ShellViewModel(foundationRepository) }
        })
        val shellState by shellViewModel.state.collectAsStateWithLifecycle()
        KhaataShell(shellState, projectRepository, workerRepository, attendanceRepository, workerCashRepository, wagePaymentAllocationRepository, wageSettlementRepository, onRetry = shellViewModel::initialize, onLock = lockViewModel::lock)
    } else {
        LockScreen(lockState, lockViewModel::digit, lockViewModel::backspace,
            lockViewModel::submit, lockViewModel::startOver, lockViewModel::lock)
    }
}
