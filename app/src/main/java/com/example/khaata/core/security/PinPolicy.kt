package com.example.khaata.core.security

/** Technical security defaults, not contractor business rules. */
object PinPolicy {
    const val MIN_LENGTH = 6
    const val MAX_LENGTH = 12

    fun isValid(pin: CharArray): Boolean =
        pin.size in MIN_LENGTH..MAX_LENGTH && pin.all { it in '0'..'9' }

    fun delayAfterFailure(failures: Int): Long = when {
        failures < 5 -> 0L
        else -> (30_000L * (1L shl (failures - 5).coerceAtMost(4))).coerceAtMost(300_000L)
    }
}
