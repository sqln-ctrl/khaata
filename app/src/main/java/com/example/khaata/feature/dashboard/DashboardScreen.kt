package com.example.khaata.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khaata.app.navigation.Destination
import com.example.khaata.core.designsystem.*
import com.example.khaata.data.repository.WorkerCashRepository
import com.example.khaata.feature.finance.FinanceViewModel
import com.example.khaata.feature.projects.moneyText

@Composable
fun DashboardScreen(finance: FinanceViewModel, cashRepository: WorkerCashRepository, onProject: (Long) -> Unit, onNavigate: (Destination) -> Unit) {
    val projects by finance.projects.collectAsStateWithLifecycle()
    val transactions by finance.transactions.collectAsStateWithLifecycle()
    val postings by finance.postings.collectAsStateWithLifecycle()
    val attendance by finance.attendance.collectAsStateWithLifecycle()
    val cash by remember(cashRepository) { cashRepository.observeAll() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val error by finance.error.collectAsStateWithLifecycle()
    val result = remember(projects, transactions, postings, attendance, cash) {
        runCatching { DashboardCalculator.calculate(projects, transactions, postings, attendance, cash) }
    }
    fun total(values: List<Long>) = runCatching { values.fold(0L, Math::addExact) }.getOrNull()
    fun amount(value: Long?) = value?.let { "PKR ${moneyText(it)}" } ?: "Not set"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp).testTag("screen_home"), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KhaataPageHeader("Dashboard", "Your active projects at a glance")
        if (error != null || result.isFailure) Text(error ?: "Could not calculate dashboard totals.", color = MaterialTheme.colorScheme.error)
        result.getOrNull()?.let { items ->
            val totals = runCatching {
                fun sum(values: List<Long>) = values.fold(0L, Math::addExact)
                listOf(sum(items.map { it.labor }), sum(items.map { it.other }), sum(items.map { it.received }), sum(items.map { it.workerDue }), sum(items.map { it.workerCredit }), sum(items.map { it.costs }))
            }.getOrNull()
            if (totals == null) Text("Dashboard totals are too large to display.", color = MaterialTheme.colorScheme.error)
            else KhaataSectionCard("Active project overview") {
                KhaataInfoRow("Projects", items.size.toString(), emphasized = true)
                KhaataInfoRow("Total posted costs", amount(totals[5]))
                KhaataInfoRow("Posted labor", amount(totals[0]))
                KhaataInfoRow("Other expenses", amount(totals[1]))
                KhaataInfoRow("Client payments", amount(totals[2]))
                KhaataInfoRow("Client balances", if (items.all { it.clientBalance != null }) amount(total(items.map { it.clientBalance!! })) else "Not set for all projects")
                KhaataInfoRow("Expense budget", if (items.all { it.project.budgetMinor != null }) amount(total(items.map { it.project.budgetMinor!! })) else "Not set for all projects")
                KhaataInfoRow("Estimated profit", if (items.all { it.profit != null }) amount(total(items.map { it.profit!! })) else "Not set for all projects")
                KhaataInfoRow("Worker balances due", amount(totals[3]))
                KhaataInfoRow("Worker credit / advances", amount(totals[4]))
                if (items.any { it.hasUnposted }) Text("Some earned labor has not been posted to project costs.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Text("Active projects", style = MaterialTheme.typography.titleMedium)
            if (items.isEmpty()) Text("No active projects yet.", color = KhaataSecondaryText)
            items.forEach { item ->
                Surface(onClick = { onProject(item.project.id) }, modifier = Modifier.fillMaxWidth().testTag("dashboard_project_${item.project.id}"), color = Color.White, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, KhaataBorder)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(item.project.name, style = MaterialTheme.typography.titleMedium, color = KhaataDeepGreen)
                        Text("${item.project.currentStage.ifBlank { "Stage not set" }} · ${item.project.progressPercent}% complete", style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(progress = { item.project.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
                        KhaataInfoRow("Posted costs", amount(item.costs))
                        KhaataInfoRow("Budget remaining", amount(item.remaining))
                        KhaataInfoRow("Client balance", amount(item.clientBalance))
                        KhaataInfoRow("Estimated profit", amount(item.profit))
                        if (item.hasUnposted) Text("Earned labor not fully posted", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Text("Explore", style = MaterialTheme.typography.titleMedium)
        listOf(Destination.Projects, Destination.Workers, Destination.Attendance, Destination.Wages, Destination.Finance, Destination.Backup).forEach { destination ->
            KhaataSecondaryButton(stringResource(destination.title), onClick = { onNavigate(destination) }, modifier = Modifier.fillMaxWidth())
        }
    }
}
