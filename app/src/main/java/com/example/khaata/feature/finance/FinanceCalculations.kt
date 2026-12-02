package com.example.khaata.feature.finance

/** Client payments remain separate from the current, editable contract value. */
fun calculateClientBalance(contractMinor: Long, paymentsMinor: List<Long>): Long =
    paymentsMinor.fold(contractMinor) { balance, amount -> Math.subtractExact(balance, amount) }
