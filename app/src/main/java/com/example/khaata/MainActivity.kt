package com.example.khaata

import android.graphics.Color
import android.os.Bundle
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.khaata.core.designsystem.SiteOsWordmark
import kotlinx.coroutines.delay
import com.example.khaata.core.security.BiometricGate
import com.example.khaata.feature.lock.LockMode
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.khaata.app.KhaataApplication
import com.example.khaata.app.KhaataRoot
import com.example.khaata.core.designsystem.KhaataTheme
import com.example.khaata.feature.lock.LockViewModel

class MainActivity : ComponentActivity() {
    private lateinit var lockViewModel: LockViewModel
    private var biometricGate: BiometricGate? = null
    private val biometricConfigured = mutableStateOf(false)
    private val biometricMessage = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val app = application as KhaataApplication
        val container = app.container
        lockViewModel = ViewModelProvider(app, viewModelFactory {
            initializer { LockViewModel(container.pinRepository, com.example.khaata.core.security.UnlockSessionStore(app)) }
        })[LockViewModel::class.java]
        // Navigation and dialog callbacks are registered later and get the first chance to handle Back.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
        if (Build.VERSION.SDK_INT >= 28) {
            biometricGate = BiometricGate(this)
            biometricConfigured.value = biometricGate?.isConfigured() == true
        }
        setContent {
            KhaataTheme {
                var showLaunch by rememberSaveable { mutableStateOf(true) }
                LaunchedEffect(Unit) { delay(1_000); showLaunch = false }
                if (showLaunch) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                        SiteOsWordmark(style = MaterialTheme.typography.displayLarge)
                    }
                } else KhaataRoot(lockViewModel, container.foundationRepository, container.projectRepository, container.workerRepository, container.attendanceRepository, container.workerCashRepository, container.wagePaymentAllocationRepository, container.wageSettlementRepository, container.backupRepository, container.financeRepository, container.staffAccessRepository,
                    biometricAvailable = biometricGate != null, biometricConfigured = biometricConfigured.value,
                    biometricMessage = biometricMessage.value,
                    onBiometricSetup = { setupBiometric() }, onBiometricDisable = { disableBiometric() },
                    onBiometricUnlock = { authenticateBiometric(false) }, onBiometricReset = { authenticateBiometric(true) })
            }
        }
    }

    private fun setupBiometric() {
        val token = lockViewModel.sessionToken()
        if (!lockViewModel.isSession(token, LockMode.Unlocked)) return
        biometricMessage.value = null
        if (Build.VERSION.SDK_INT >= 28) biometricGate?.setup(
            stillAuthorized = { lockViewModel.isSession(token, LockMode.Unlocked) },
            complete = { error ->
                biometricConfigured.value = biometricGate?.isConfigured() == true
                biometricMessage.value = error ?: "Biometric access enabled."
            })
    }

    private fun disableBiometric() {
        val token = lockViewModel.sessionToken()
        if (!lockViewModel.isSession(token, LockMode.Unlocked)) return
        if (Build.VERSION.SDK_INT >= 28) runCatching { biometricGate?.disable() }
            .onSuccess { biometricConfigured.value = false; biometricMessage.value = "Biometric access disabled." }
            .onFailure { biometricMessage.value = "Could not disable biometric access." }
    }

    private fun authenticateBiometric(reset: Boolean) {
        val token = lockViewModel.sessionToken()
        if (!lockViewModel.isSession(token, LockMode.Unlock)) return
        biometricMessage.value = null
        if (Build.VERSION.SDK_INT >= 28) biometricGate?.authenticate(
            if (reset) "Authenticate to reset your PIN" else "Unlock SiteOS",
            stillAuthorized = { lockViewModel.isSession(token, LockMode.Unlock) },
            complete = { success ->
                if (success) lockViewModel.biometricAuthenticated(token, reset)
                else if (lockViewModel.isSession(token, LockMode.Unlock)) biometricMessage.value = "Biometric authentication failed or is unavailable. Use your PIN."
            })
    }

    override fun onStart() {
        super.onStart()
        lockViewModel.checkSessionExpiry()
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= 28) biometricGate?.cancel()
        super.onDestroy()
    }
}
