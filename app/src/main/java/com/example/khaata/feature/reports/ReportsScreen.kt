package com.example.khaata.feature.reports

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.khaata.core.designsystem.*
import com.example.khaata.core.database.*
import com.example.khaata.data.repository.*
import com.example.khaata.feature.attendance.AttendanceViewModel
import com.example.khaata.feature.finance.FinanceViewModel
import com.example.khaata.feature.projects.moneyText
import com.example.khaata.feature.projects.validDate
import com.example.khaata.feature.wages.WageCalculator
import com.example.khaata.feature.wages.WageReviewViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun ReportsScreen(finance: FinanceViewModel, attendanceRepository: AttendanceRepository, workerRepository: WorkerRepository, projectRepository: ProjectRepository, cashRepository: WorkerCashRepository, paymentRepository: WagePaymentAllocationRepository, settlementRepository: WageSettlementRepository) {
    val wages: WageReviewViewModel = viewModel(factory = viewModelFactory { initializer { WageReviewViewModel(attendanceRepository, workerRepository, projectRepository, cashRepository, paymentRepository, settlementRepository) } })
    val projects by wages.projects.collectAsStateWithLifecycle()
    val workers by wages.workers.collectAsStateWithLifecycle()
    val entries by wages.entries.collectAsStateWithLifecycle()
    val cash by wages.cash.collectAsStateWithLifecycle()
    val allocations by wages.allocations.collectAsStateWithLifecycle()
    val settlements by wages.settlements.collectAsStateWithLifecycle()
    val advances by wages.advanceAllocations.collectAsStateWithLifecycle()
    val adjustments by wages.adjustments.collectAsStateWithLifecycle()
    val transactions by finance.transactions.collectAsStateWithLifecycle()
    val postings by finance.postings.collectAsStateWithLifecycle()
    val wageError by wages.error.collectAsStateWithLifecycle()
    val financeError by finance.error.collectAsStateWithLifecycle()
    var projectId by rememberSaveable { mutableStateOf<Long?>(null) }
    var type by rememberSaveable { mutableStateOf("Attendance") }
    var start by rememberSaveable { mutableStateOf(AttendanceViewModel.today()) }
    var end by rememberSaveable { mutableStateOf(AttendanceViewModel.today()) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var exportLines by remember { mutableStateOf<List<String>?>(null) }
    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val snapshot = exportLines
        exportLines = null
        if (uri != null && snapshot != null) {
            busy = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val file = writeReportPdf(context, snapshot)
                        try {
                            requireNotNull(context.contentResolver.openOutputStream(uri, "w")).use { output -> file.inputStream().use { it.copyTo(output) } }
                        } finally { file.delete() }
                    }
                } catch (_: Exception) { error = "Could not save the PDF." } finally { busy = false }
            }
        }
    }
    val project = projects.firstOrNull { it.id == projectId }
    val validRange = start.isNotBlank() && end.isNotBlank() && validDate(start) && validDate(end) && start <= end
    // Reading each flow ensures the report updates when its underlying ledger changes.
    val lines = remember(project, type, start, end, entries, workers, cash, allocations, settlements, advances, adjustments, transactions, postings) {
        buildReport(project, type, start, end, validRange, entries, workers, cash, allocations, settlements, transactions, postings, wages)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KhaataPageHeader("Reports", "Create and share a PDF from your local records.")
        if (wageError != null || financeError != null) Text(wageError ?: financeError.orEmpty(), color = MaterialTheme.colorScheme.error)
        KhaataSectionCard("Project") {
            if (projects.isEmpty()) Text("No projects available.")
            projects.forEach { KhaataChoiceRow(it.name, projectId == it.id) { projectId = it.id } }
        }
        KhaataSectionCard("Report type") { listOf("Attendance", "Weekly wages", "Expenses", "Project summary").forEach { choice -> KhaataChoiceRow(choice, type == choice) { type = choice } } }
        if (type != "Project summary") KhaataSectionCard("Date range") {
            Text("Use today to select a period, or enter a custom range.", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Today" to ReportPeriod.DAY, "This week" to ReportPeriod.WEEK, "This month" to ReportPeriod.MONTH).forEach { (label, period) ->
                    TextButton(onClick = {
                        val range = reportPeriodContaining(AttendanceViewModel.today(), period)
                        start = range.start
                        end = range.endInclusive
                    }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 2.dp)) { Text(label, maxLines = 1) }
                }
            }
            Text("Weeks run Thursday through Wednesday.", style = MaterialTheme.typography.bodySmall, color = KhaataSecondaryText)
            KhaataFormField(start, { start = it }, "From (YYYY-MM-DD)")
            KhaataFormField(end, { end = it }, "To (YYYY-MM-DD)")
            if (!validRange) Text("Enter a valid date range.", color = MaterialTheme.colorScheme.error)
        }
        if (project != null && (validRange || type == "Project summary") && lines == null) Text("Could not calculate the report.", color = MaterialTheme.colorScheme.error)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (lines != null) {
            KhaataSectionCard("Preview") { lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) } }
            KhaataSecondaryButton("Save PDF", enabled = !busy && wageError == null && financeError == null, onClick = {
                exportLines = lines
                try { savePdf.launch("siteos-report.pdf") } catch (_: Exception) { exportLines = null; error = "No PDF destination is available." }
            }, modifier = Modifier.fillMaxWidth())
            KhaataPrimaryButton("Share PDF", enabled = !busy && wageError == null && financeError == null, onClick = {
                busy = true; error = null
                scope.launch {
                    try {
                        val file = withContext(Dispatchers.IO) { writeReportPdf(context, lines) }
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.financefiles", file)
                        val intent = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(Intent.createChooser(intent, "Share report"))
                    } catch (_: Exception) { error = "Could not create or share the PDF." } finally { busy = false }
                }
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun buildReport(project: ProjectEntity?, type: String, start: String, end: String, validRange: Boolean,
    entries: List<AttendanceEntity>, workers: List<WorkerEntity>, cash: List<WorkerCashEntity>,
    allocations: List<WagePaymentAllocationEntity>, settlements: List<WageSettlementEntity>,
    transactions: List<FinanceTransactionEntity>, postings: List<LaborPostingEntity>, wages: WageReviewViewModel): List<String>? {
        return if (project == null || (type != "Project summary" && !validRange)) null else runCatching {
            val names = workers.associate { it.id to it.name }
            fun name(id: Long) = names[id] ?: "Worker $id"
            fun amount(value: Long?) = value?.let { "PKR ${moneyText(it)}" } ?: "Not set"
            fun sum(values: List<Long>) = values.fold(0L, Math::addExact)
            val result = mutableListOf("SiteOS - $type report", "Project: ${project.name}")
            if (type != "Project summary") result += "Period: $start to $end (inclusive)"
            result += ""
            when (type) {
                "Attendance" -> {
                    val rows = entries.filter { it.projectId == project.id && it.date in start..end }.sortedWith(compareBy({ it.date }, { name(it.workerId) }))
                    if (rows.isEmpty()) result += "No attendance in this period."
                    rows.forEach { row -> result += "${row.date} | ${name(row.workerId)} | ${row.status}" + if (row.status == "Half-day") " | ${amount(row.halfDayMinor)}" else "" }
                }
                "Weekly wages" -> {
                    val first = WageCalculator.periodContaining(start).start
                    val last = WageCalculator.periodContaining(end).start
                    result += "Thursday weeks overlapping the selected dates."
                    val keys = (entries.filter { it.projectId == project.id }.map { it.workerId to WageCalculator.periodContaining(it.date).start } + settlements.filter { it.projectId == project.id }.map { it.workerId to it.periodStart } + allocations.mapNotNull { allocation -> cash.firstOrNull { it.id == allocation.paymentId && it.projectId == project.id }?.let { it.workerId to allocation.periodStart } }).distinct().filter { it.second in first..last }.sortedWith(compareBy({ it.second }, { name(it.first) }))
                    if (keys.isEmpty()) result += "No wage records in this period."
                    keys.forEach { (worker, week) ->
                        val review = requireNotNull(wages.review(worker, project.id, week))
                        result += "${name(worker)} | ${review.period.start} to ${review.period.endExclusive} (exclusive)"
                        result += "Days: ${review.summary.fullDays} present, ${review.summary.halfDays} half-day, ${review.summary.absences} absent"
                        val gross = Math.addExact(Math.addExact(review.balanceMinor, review.advanceMinor), review.paidMinor)
                        result += "Gross: ${amount(gross)} | Advances applied: ${amount(review.advanceMinor)} | Payments allocated: ${amount(review.paidMinor)}"
                        result += if (review.balanceMinor < 0) "Credit: ${amount(Math.negateExact(review.balanceMinor))}" else "Balance: ${amount(review.balanceMinor)}"
                    }
                }
                "Expenses" -> {
                    val rows = transactions.filter { it.projectId == project.id && it.kind == "Expense" && it.date in start..end }.sortedBy { it.date }
                    val labor = postings.filter { it.projectId == project.id && it.postedDate in start..end }.sortedBy { it.postedDate }
                    if (rows.isEmpty() && labor.isEmpty()) result += "No posted expenses in this period."
                    rows.forEach { result += "${it.date} | ${it.category} | ${amount(it.amountMinor)} | ${it.notes}" }
                    labor.forEach { result += "${it.postedDate} | Labor | ${name(it.workerId)} | ${amount(it.amountMinor)}" }
                    if (rows.isNotEmpty() || labor.isNotEmpty()) {
                        result += ""
                        result += "Category totals:"
                        rows.groupBy { it.category }.entries.sortedBy { it.key.lowercase(Locale.ROOT) }.forEach { (category, items) ->
                            result += "$category: ${amount(sum(items.map { it.amountMinor }))}"
                        }
                        if (labor.isNotEmpty()) result += "Posted labor: ${amount(sum(labor.map { it.amountMinor }))}"
                    }
                    result += "Total posted expenses: ${amount(sum(rows.map { it.amountMinor } + labor.map { it.amountMinor }))}"
                }
                else -> {
                    val expenses = sum(transactions.filter { it.projectId == project.id && it.kind == "Expense" }.map { it.amountMinor })
                    val labor = sum(postings.filter { it.projectId == project.id }.map { it.amountMinor })
                    val costs = Math.addExact(expenses, labor)
                    val received = sum(transactions.filter { it.projectId == project.id && it.kind == "Client payment" }.map { it.amountMinor })
                    result += listOf("Status: ${project.status}", "Stage: ${project.currentStage.ifBlank { "Not set" }}", "Progress: ${project.progressPercent}%", "Expense budget: ${amount(project.budgetMinor)}", "Contract value: ${amount(project.contractMinor)}", "Posted labor: ${amount(labor)}", "Other expenses: ${amount(expenses)}", "Total posted costs: ${amount(costs)}", "Client payments: ${amount(received)}", "Client balance: ${amount(project.contractMinor?.let { Math.subtractExact(it, received) })}", "Remaining budget: ${amount(project.budgetMinor?.let { Math.subtractExact(it, costs) })}", "Estimated profit: ${amount(project.contractMinor?.let { Math.subtractExact(it, costs) })}")
                    val differences = laborPostingDifferences(project.id, entries, postings)
                    val unposted = sum(differences.filter { it > 0 })
                    val overposted = sum(differences.filter { it < 0 }.map { Math.negateExact(it) })
                    result += "Unposted earned labor: ${amount(unposted)}"
                    if (overposted > 0) result += "Labor posted above current earnings: ${amount(overposted)}"
                    if (differences.isNotEmpty()) result += "Estimated profit uses posted labor; labor posting differences need review."
                }
            }
            result.toList()
        }.getOrNull()
}

private fun writeReportPdf(context: Context, lines: List<String>): File {
    val directory = File(context.cacheDir, "reports").apply { mkdirs() }
    val file = File.createTempFile("khaata-report-", ".pdf", directory)
    val document = PdfDocument()
    try {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; color = PrimaryText.toArgb() }
        var page: PdfDocument.Page? = null
        var y = 0f
        var pageNumber = 0
        fun newPage() {
            page?.let { document.finishPage(it) }
            page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pageNumber).create())
            y = 45f
        }
        newPage()
        lines.forEach { line ->
            var remaining = line
            if (remaining.isEmpty()) y += 16f
            while (remaining.isNotEmpty()) {
                if (y > 800f) newPage()
                val count = paint.breakText(remaining, true, 505f, null).coerceAtLeast(1)
                page!!.canvas.drawText(remaining.substring(0, count), 45f, y, paint)
                y += 16f
                remaining = remaining.substring(count)
            }
        }
        page?.let { document.finishPage(it) }
        file.outputStream().use { document.writeTo(it) }
        return file
    } finally { document.close() }
}
