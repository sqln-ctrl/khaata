package com.example.khaata

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val container = (application as KhaataApplication).container
        lockViewModel = ViewModelProvider(this, viewModelFactory {
            initializer { LockViewModel(container.pinRepository) }
        })[LockViewModel::class.java]
        setContent {
            KhaataTheme {
                KhaataRoot(lockViewModel, container.foundationRepository, container.projectRepository, container.workerRepository, container.attendanceRepository, container.workerCashRepository, container.wagePaymentAllocationRepository, container.wageSettlementRepository)
            }
        }
    }

    override fun onStop() {
        // Rotation retains the in-memory session; backgrounding and process death do not.
        if (!isChangingConfigurations) lockViewModel.lock()
        super.onStop()
    }
}
