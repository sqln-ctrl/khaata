package com.example.khaata.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WagePaymentAllocationDao {
    @Query("SELECT * FROM wage_payment_allocations ORDER BY id") abstract fun observeAll(): Flow<List<WagePaymentAllocationEntity>>
    @Query("SELECT * FROM worker_cash WHERE id = :id") abstract suspend fun getCash(id: Long): WorkerCashEntity?
    @Query("SELECT * FROM wage_payment_allocations WHERE paymentId = :id") abstract suspend fun allocationsForPayment(id: Long): List<WagePaymentAllocationEntity>
    @Insert protected abstract suspend fun insert(allocation: WagePaymentAllocationEntity)
    @Transaction open suspend fun allocate(paymentId: Long, periodStart: String, amountMinor: Long) {
        val payment = requireNotNull(getCash(paymentId))
        require(payment.kind == "Wage payment" && amountMinor > 0)
        val existing = allocationsForPayment(paymentId).fold(0L) { sum, item -> Math.addExact(sum, item.amountMinor) }
        require(existing <= payment.amountMinor && amountMinor <= payment.amountMinor - existing)
        insert(WagePaymentAllocationEntity(paymentId = paymentId, periodStart = periodStart, amountMinor = amountMinor))
    }
}
