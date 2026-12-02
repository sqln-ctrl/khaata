package com.example.khaata.feature.dashboard

import com.example.khaata.core.database.*
import com.example.khaata.feature.wages.WageCalculator
import com.example.khaata.feature.wages.WageDay

data class ProjectOverview(val project: ProjectEntity, val labor: Long, val other: Long, val received: Long, val workerDue: Long, val workerCredit: Long, val hasUnposted: Boolean) {
    val costs get() = Math.addExact(labor, other)
    val profit get() = project.contractMinor?.let { Math.subtractExact(it, costs) }
    val remaining get() = project.budgetMinor?.let { Math.subtractExact(it, costs) }
    val clientBalance get() = project.contractMinor?.let { Math.subtractExact(it, received) }
}

object DashboardCalculator {
    fun calculate(projects: List<ProjectEntity>, transactions: List<FinanceTransactionEntity>, postings: List<LaborPostingEntity>, attendance: List<AttendanceEntity>, cash: List<WorkerCashEntity>): List<ProjectOverview> =
        projects.filter { it.status == "Pending" || it.status == "Ongoing" }.map { project ->
            val rows = attendance.filter { it.projectId == project.id }
            val posted = postings.filter { it.projectId == project.id }
            fun sum(values: List<Long>) = values.fold(0L, Math::addExact)
            val periods = rows.groupBy { it.workerId to WageCalculator.periodContaining(it.date).start }
            val postedPeriods = posted.groupBy { it.workerId to it.periodStart }
            val unposted = (periods.keys + postedPeriods.keys).any { key ->
                val earned = WageCalculator.summarize(periods[key].orEmpty().map { WageDay(it.status, it.dailyRateMinor, it.halfDayMinor) }).grossMinor
                earned != sum(postedPeriods[key].orEmpty().map { it.amountMinor })
            }
            val paid = cash.filter { it.projectId == project.id }.groupBy { it.workerId }
            val worked = rows.groupBy { it.workerId }
            val balances = (worked.keys + paid.keys).map { worker ->
                val earned = WageCalculator.summarize(worked[worker].orEmpty().map { WageDay(it.status, it.dailyRateMinor, it.halfDayMinor) }).grossMinor
                Math.subtractExact(earned, sum(paid[worker].orEmpty().map { it.amountMinor }))
            }
            ProjectOverview(project, sum(posted.map { it.amountMinor }),
                sum(transactions.filter { it.projectId == project.id && it.kind == "Expense" }.map { it.amountMinor }),
                sum(transactions.filter { it.projectId == project.id && it.kind == "Client payment" }.map { it.amountMinor }),
                sum(balances.filter { it > 0 }), sum(balances.filter { it < 0 }.map { Math.negateExact(it) }), unposted).also { it.costs; it.profit; it.remaining; it.clientBalance }
        }
}
