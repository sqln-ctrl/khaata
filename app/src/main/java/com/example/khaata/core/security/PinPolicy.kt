package com.example.khaata.core.security

/** Technical security defaults, not contractor business rules. */
object PinPolicy {
    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 4
    const val LEGACY_MAX_LENGTH = 12

    fun isValid(pin: CharArray): Boolean =
        pin.size == 4 && pin.all { it in '0'..'9' }

    fun isValidForUnlock(pin: CharArray): Boolean =
        (pin.size == 4 || pin.size in 6..LEGACY_MAX_LENGTH) && pin.all { it in '0'..'9' }

    fun delayAfterFailure(failures: Int): Long = when {
        failures < 5 -> 0L
        else -> (30_000L * (1L shl (failures - 5).coerceAtMost(4))).coerceAtMost(300_000L)
    }
}
