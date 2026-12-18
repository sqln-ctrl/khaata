package com.example.khaata.feature.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.khaata.data.repository.ProjectRepository
import com.example.khaata.feature.projects.ProjectsScreen
import com.example.khaata.R
import com.example.khaata.app.navigation.Destination
import com.example.khaata.core.designsystem.KhaataDeepGreen
import com.example.khaata.core.designsystem.KhaataPaleGreen

@Composable
fun KhaataShell(state: ShellState, projectRepository: ProjectRepository, workerRepository: com.example.khaata.data.repository.WorkerRepository, attendanceRepository: com.example.khaata.data.repository.AttendanceRepository, workerCashRepository: com.example.khaata.data.repository.WorkerCashRepository, wagePaymentAllocationRepository: com.example.khaata.data.repository.WagePaymentAllocationRepository, wageSettlementRepository: com.example.khaata.data.repository.WageSettlementRepository, backupState: com.example.khaata.feature.backup.BackupState, financeViewModel: com.example.khaata.feature.finance.FinanceViewModel, onReceipt: () -> Unit, onCamera: () -> Unit, onExport: () -> Unit, onRestore: () -> Unit, onClearBackup: () -> Unit, onRetry: () -> Unit, onLock: () -> Unit, biometricAvailable: Boolean, biometricConfigured: Boolean, biometricMessage: String?, onBiometricSetup: () -> Unit, onBiometricDisable: () -> Unit, foundationRepository: com.example.khaata.data.repository.FoundationRepository, staffAccessRepository: com.example.khaata.data.repository.StaffAccessRepository, onChangePin: () -> Unit) {
    val financeDraft by financeViewModel.draft.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    var requestedProjectId by rememberSaveable { mutableStateOf<Long?>(null) }
    val entry by navController.currentBackStackEntryAsState()
    val destination = Destination.entries.firstOrNull { it.route == entry?.destination?.route } ?: Destination.Home
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = com.example.khaata.core.designsystem.KhaataSheet, tonalElevation = 0.dp) {
                Destination.primary.forEach { item ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val hovered by interactionSource.collectIsHoveredAsState()
                    NavigationBarItem(
                        selected = destination == item,
                        interactionSource = interactionSource,
                        onClick = {
                            if (state == ShellState.Ready) {
                                if (item == Destination.Home) {
                                    navController.popBackStack(Destination.Home.route, inclusive = false)
                                } else {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        },
                        icon = {
                            val icon = when (item) {
                                Destination.Home -> R.drawable.ic_nav_home
                                Destination.Projects -> R.drawable.ic_nav_projects
                                Destination.Workers -> R.drawable.ic_nav_workers
                                else -> R.drawable.ic_nav_reports
                            }
                            androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(icon), contentDescription = null)
                        },
                        label = { Text(stringResource(item.title)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = com.example.khaata.core.designsystem.OnPrimary,
                            selectedTextColor = com.example.khaata.core.designsystem.Primary,
                            indicatorColor = com.example.khaata.core.designsystem.Primary,
                            unselectedIconColor = com.example.khaata.core.designsystem.SecondaryText,
                            unselectedTextColor = com.example.khaata.core.designsystem.SecondaryText,
                        ),
                        modifier = Modifier.background(if (hovered && destination != item) com.example.khaata.core.designsystem.KhaataSelectionSurface else com.example.khaata.core.designsystem.Transparent, RoundedCornerShape(24.dp)).testTag("nav_${item.route}"),
                    )
                }
            }
        },
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets)) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                com.example.khaata.core.designsystem.SiteOsWordmark(style = MaterialTheme.typography.headlineLarge)
                androidx.compose.material3.IconButton(onClick = { navController.navigate(Destination.Settings.route) { launchSingleTop = true } }, modifier = Modifier.testTag("open_settings")) {
                    androidx.compose.material3.Icon(painter = androidx.compose.ui.res.painterResource(com.example.khaata.R.drawable.ic_settings), contentDescription = "Settings", tint = com.example.khaata.core.designsystem.Primary)
                }
            }
            if (destination == Destination.Backup && biometricAvailable) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (biometricConfigured) "Biometric access enabled" else "Biometric access", modifier = Modifier.weight(1f))
                    TextButton(onClick = if (biometricConfigured) onBiometricDisable else onBiometricSetup) { Text(if (biometricConfigured) "Disable" else "Enable") }
                }
                if (biometricMessage != null) Text(biometricMessage, modifier = Modifier.padding(horizontal = 22.dp), style = MaterialTheme.typography.bodySmall)
            }
            if (destination != Destination.Backup && (backupState.busy || backupState.pending != null || backupState.message != null)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(backupState.message ?: "Finishing backup operation?", modifier = Modifier.weight(1f),
                        color = if (backupState.error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium)
                    if (backupState.message != null) TextButton(onClick = onClearBackup) { Text("Dismiss") }
                }
            }
            if (state == ShellState.Ready && destination != Destination.Finance && financeDraft != null) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Finance entry in progress", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { navController.navigate(Destination.Finance.route) }) { Text("Resume") }
                }
            }
            when (state) {
                ShellState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                ShellState.StorageError -> Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(R.string.database_error))
                    Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
                ShellState.Ready -> NavHost(navController, startDestination = Destination.Home.route) {
                    Destination.entries.forEach { target ->
                        composable(target.route) {
                            when (target) {
                                Destination.Home -> com.example.khaata.feature.dashboard.DashboardScreen(financeViewModel, workerCashRepository, workerRepository,
                                    onProject = { id -> requestedProjectId = id; navController.navigate(Destination.Projects.route) { launchSingleTop = true } },
                                    onNavigate = { navController.navigate(it.route) })
                                Destination.Projects -> ProjectsScreen(projectRepository, requestedProjectId) { requestedProjectId = null }
                                Destination.Workers -> com.example.khaata.feature.workers.WorkersScreen(workerRepository, projectRepository)
                                Destination.Reports -> com.example.khaata.feature.reports.ReportsScreen(financeViewModel, attendanceRepository, workerRepository, projectRepository, workerCashRepository, wagePaymentAllocationRepository, wageSettlementRepository)
                                Destination.Attendance -> com.example.khaata.feature.attendance.AttendanceScreen(attendanceRepository, workerRepository, projectRepository, wageSettlementRepository)
                                Destination.Finance -> com.example.khaata.feature.finance.FinanceScreen(financeViewModel, onReceipt, onCamera)
                                Destination.Settings -> com.example.khaata.feature.settings.SettingsScreen(foundationRepository, staffAccessRepository, onChangePin, onLock, biometricAvailable, biometricConfigured, biometricMessage, onBiometricSetup, onBiometricDisable, onBackup = { navController.navigate(Destination.Backup.route) { launchSingleTop = true } })
                                Destination.Backup -> com.example.khaata.feature.backup.BackupScreen(backupState, onExport, onRestore, onClearBackup)
                                Destination.Wages -> com.example.khaata.feature.wages.WageReviewScreen(attendanceRepository, workerRepository, projectRepository, workerCashRepository, wagePaymentAllocationRepository, wageSettlementRepository)
                                else -> FeaturePlaceholder(target, onBack = { navController.popBackStack() })
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun HomePlaceholder(onNavigate: (Destination) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp)
            .testTag("screen_home"),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.welcome), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.home_intro), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Card(colors = CardDefaults.cardColors(containerColor = KhaataDeepGreen, contentColor = com.example.khaata.core.designsystem.OnPrimary),
            modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.home_card_label), color = KhaataPaleGreen,
                    style = MaterialTheme.typography.labelMedium)
                Text(stringResource(R.string.home_card_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.home_card_description), color = KhaataPaleGreen,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text(stringResource(R.string.explore), style = MaterialTheme.typography.titleMedium)
        listOf(Destination.Projects, Destination.Workers, Destination.Attendance,
            Destination.Wages, Destination.Finance, Destination.Backup).forEach { destination ->
            Card(onClick = { onNavigate(destination) }, modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(destination.title), style = MaterialTheme.typography.titleSmall)
                    Text("›", modifier = Modifier.clearAndSetSemantics {}, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun FeaturePlaceholder(destination: Destination, onBack: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(22.dp).testTag("screen_${destination.route}"), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 480.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(destination.title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(destination.description), textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.coming_soon), style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
            if (destination !in Destination.primary) {
                TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
            }
        }
    }
}
