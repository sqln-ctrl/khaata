package com.example.khaata.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.khaata.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khaata.app.navigation.Destination
import com.example.khaata.core.designsystem.*
import com.example.khaata.data.repository.WorkerCashRepository
import com.example.khaata.data.repository.WorkerRepository
import com.example.khaata.feature.finance.FinanceViewModel
import com.example.khaata.feature.projects.moneyText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun DashboardScreen(finance: FinanceViewModel, cashRepository: WorkerCashRepository, workerRepository: WorkerRepository, onProject: (Long) -> Unit, onNavigate: (Destination) -> Unit) {
    val projects by finance.projects.collectAsStateWithLifecycle()
    val transactions by finance.transactions.collectAsStateWithLifecycle()
    val postings by finance.postings.collectAsStateWithLifecycle()
    val attendance by finance.attendance.collectAsStateWithLifecycle()
    val assignments by remember(workerRepository) { workerRepository.observeAssignments() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val cash by remember(cashRepository) { cashRepository.observeAll() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val error by finance.error.collectAsStateWithLifecycle()
    val result = remember(projects, transactions, postings, attendance, cash) {
        runCatching { DashboardCalculator.calculate(projects, transactions, postings, attendance, cash) }
    }
    fun total(values: List<Long>) = runCatching { values.fold(0L, Math::addExact) }.getOrNull()
    fun amount(value: Long?) = value?.let { "Rs. ${moneyText(it)}" } ?: "Not set"
    val now = Calendar.getInstance()
    val greeting = when (now.get(Calendar.HOUR_OF_DAY)) { in 0..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).testTag("screen_home"), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(SimpleDateFormat("EEEE, d MMMM yyyy", Locale.ENGLISH).format(now.time).uppercase(Locale.ENGLISH), color = KhaataSecondaryText, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
            Text(greeting, color = KhaataInk, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("A clear view of every construction site.", color = KhaataSecondaryText, style = MaterialTheme.typography.bodySmall)
        }
        if (error != null || result.isFailure) Text(error ?: "Could not calculate dashboard totals.", color = MaterialTheme.colorScheme.error)
        result.getOrNull()?.let { items ->
            val costs = total(items.map { it.costs })
            val receivable = if (items.all { it.clientBalance != null }) total(items.map { it.clientBalance!! }) else null
            val activeAssignments = assignments.filter { it.endedAt == null && items.any { item -> item.project.id == it.projectId } }
            Surface(color = KhaataDeepGreen, shape = RoundedCornerShape(19.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("TOTAL PROJECT SPEND", color = Color(0xFFB8D1C5), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
                    Text(if (costs == null) "Too large to display" else amount(costs), color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Across ${items.size} active projects", color = Color(0xFFD0E0D6), style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(color = Color(0xFF3D6456))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SummaryStat(items.size.toString().padStart(2, '0'), "Active sites")
                        SummaryStat(activeAssignments.map { it.workerId }.distinct().size.toString(), "Workers")
                        SummaryStat(amount(receivable), "Receivable")
                    }
                }
            }
            if (items.any { it.hasUnposted }) Text("Some earned labor has not been posted to project costs.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Text("Quick actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickAction("Attendance", R.drawable.ic_attendance, Modifier.weight(1f)) { onNavigate(Destination.Attendance) }
                QuickAction("Add expense", null, Modifier.weight(1f)) { onNavigate(Destination.Finance) }
                QuickAction("Weekly wages", R.drawable.ic_wages, Modifier.weight(1f)) { onNavigate(Destination.Wages) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Your projects", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = { onNavigate(Destination.Projects) }) { Text("View all") }
            }
            if (items.isEmpty()) Text("No active projects yet.", color = KhaataSecondaryText)
            items.forEach { item ->
                val workerCount = activeAssignments.count { it.projectId == item.project.id }
                Surface(onClick = { onProject(item.project.id) }, modifier = Modifier.fillMaxWidth().testTag("dashboard_project_${item.project.id}"), color = Color.White, shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, KhaataBorder)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(item.project.name, style = MaterialTheme.typography.titleSmall, color = KhaataInk)
                            Text("$workerCount workers ? ${item.project.status}", style = MaterialTheme.typography.bodySmall, color = KhaataSecondaryText)
                        }
                        Column(Modifier.width(74.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${item.project.progressPercent}%", color = KhaataActionGreen, style = MaterialTheme.typography.labelLarge)
                            LinearProgressIndicator(progress = { item.project.progressPercent / 100f }, modifier = Modifier.fillMaxWidth().height(5.dp), color = KhaataActionGreen, trackColor = Color(0xFFF0F3F1))
                        }
                    }
                }
            }
            var showDetails by remember { mutableStateOf(false) }
            TextButton(onClick = { showDetails = !showDetails }) { Text(if (showDetails) "Hide financial overview" else "Financial overview") }
            if (showDetails) KhaataSectionCard("Active project overview") {
                FinancialTableRow("Category", "Amount", header = true)
                FinancialTableRow("Total project costs", amount(costs))
                FinancialTableRow("Posted labor", amount(total(items.map { it.labor })))
                FinancialTableRow("Other expenses", amount(total(items.map { it.other })))
                FinancialTableRow("Client payments", amount(total(items.map { it.received })))
                FinancialTableRow("Client balances", amount(receivable))
                FinancialTableRow("Expense budget", if (items.all { it.project.budgetMinor != null }) amount(total(items.map { it.project.budgetMinor!! })) else "Not set for all projects")
                FinancialTableRow("Estimated profit", if (items.all { it.profit != null }) amount(total(items.map { it.profit!! })) else "Not set for all projects")
                FinancialTableRow("Worker balances due", amount(total(items.map { it.workerDue })))
                FinancialTableRow("Worker credit / advances", amount(total(items.map { it.workerCredit })))
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun SummaryStat(value: String, label: String) {
    Column { Text(value, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Text(label, color = Color(0xFFC0D4C8), style = MaterialTheme.typography.labelSmall) }
}

@Composable
private fun QuickAction(label: String, icon: Int?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.height(95.dp), color = Color.White, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, KhaataBorder)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(32.dp).background(KhaataPaleGreen, CircleShape), contentAlignment = Alignment.Center) { if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = KhaataActionGreen) else Text("+", color = KhaataActionGreen, fontSize = 20.sp) }
            Text(label, color = KhaataInk, style = MaterialTheme.typography.labelMedium, maxLines = 2)
        }
    }
}

@Composable
private fun FinancialTableRow(label: String, value: String, header: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), fontWeight = if (header) FontWeight.Bold else FontWeight.Normal, style = MaterialTheme.typography.bodyMedium)
        Text(value, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End, fontWeight = if (header) FontWeight.Bold else FontWeight.Normal, style = MaterialTheme.typography.bodyMedium)
    }
    HorizontalDivider(color = KhaataBorder)
}
