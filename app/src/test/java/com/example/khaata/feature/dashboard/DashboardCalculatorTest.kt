package com.example.khaata.feature.dashboard

import com.example.khaata.core.database.*
import org.junit.Assert.*
import org.junit.Test

class DashboardCalculatorTest {
    @Test fun postedCostsAndCashStaySeparateAndProjectScoped() {
        val projects = listOf(ProjectEntity(id = 1, name = "Site", status = "Ongoing", budgetMinor = 30000, contractMinor = 50000), ProjectEntity(id = 2, name = "Archived", status = "Archived"))
        val attendance = listOf(AttendanceEntity(workerId = 4, projectId = 1, date = "2026-01-01", status = "Present", dailyRateMinor = 10000, halfDayMinor = null))
        val cash = listOf(WorkerCashEntity(workerId = 4, projectId = 1, date = "2026-01-01", kind = "Advance", amountMinor = 3000))
        val transactions = listOf(FinanceTransactionEntity(projectId = 1, kind = "Expense", amountMinor = 2000, date = "2026-01-01", category = "Other", reference = "", notes = ""), FinanceTransactionEntity(projectId = 1, kind = "Client payment", amountMinor = 12000, date = "2026-01-01", category = "", reference = "", notes = ""))
        val posting = LaborPostingEntity(projectId = 1, workerId = 4, periodStart = "2026-01-01", postedDate = "2026-01-01", amountMinor = 5000)
        val result = DashboardCalculator.calculate(projects, transactions, listOf(posting), attendance, cash).single()
        assertEquals(7000L, result.costs)
        assertEquals(43000L, result.profit!!)
        assertEquals(23000L, result.remaining!!)
        assertEquals(38000L, result.clientBalance!!)
        assertEquals(7000L, result.workerDue)
        assertEquals(0L, result.workerCredit)
        assertTrue(result.hasUnposted)
    }

    @Test fun workerCreditDoesNotCancelAnotherWorkersDue() {
        val project = ProjectEntity(id = 1, name = "Site", status = "Pending")
        val attendance = listOf(AttendanceEntity(workerId = 1, projectId = 1, date = "2026-01-01", status = "Present", dailyRateMinor = 1000, halfDayMinor = null))
        val cash = listOf(WorkerCashEntity(workerId = 2, projectId = 1, date = "2026-01-01", kind = "Advance", amountMinor = 600))
        val result = DashboardCalculator.calculate(listOf(project), emptyList(), emptyList(), attendance, cash).single()
        assertEquals(1000L, result.workerDue)
        assertEquals(600L, result.workerCredit)
        assertNull(result.profit)
        assertNull(result.remaining)
    }
}
