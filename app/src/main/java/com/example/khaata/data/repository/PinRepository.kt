package com.example.khaata.data.repository

import com.example.khaata.core.security.PinHasher
import com.example.khaata.core.security.PinPolicy
import com.example.khaata.core.security.PinRecord
import com.example.khaata.core.security.PinStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class PinAlreadyUsedException : IllegalArgumentException()

sealed interface PinStatus {
    data object SetupRequired : PinStatus
    data class Locked(val retryAfterMillis: Long = 0, val maxPinLength: Int = PinPolicy.LEGACY_MAX_LENGTH) : PinStatus
}

sealed interface UnlockResult {
    data object Unlocked : UnlockResult
    data class Rejected(val retryAfterMillis: Long) : UnlockResult
}

interface PinRepository {
    suspend fun status(): PinStatus
    /** Takes ownership of the supplied array and clears it, including on failure. */
    suspend fun enroll(pin: CharArray)
    suspend fun unlock(pin: CharArray): UnlockResult
    suspend fun pinInUse(pin: CharArray): Boolean = false
    suspend fun resetAfterBiometric(pin: CharArray)
}

class OfflinePinRepository(
    private val store: PinStore,
    private val hasher: PinHasher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val staffCredentials: suspend () -> List<com.example.khaata.core.database.StaffAccessEntity> = { emptyList() },
) : PinRepository {
    private val mutex = Mutex()

    override suspend fun status(): PinStatus = withContext(dispatcher) {
        mutex.withLock {
            store.read()?.let { record ->
                // Older staff credentials do not record their length; do not lock them out.
                val maxLength = if (staffCredentials().isNotEmpty()) PinPolicy.LEGACY_MAX_LENGTH else record.pinLength ?: PinPolicy.LEGACY_MAX_LENGTH
                PinStatus.Locked(remainingDelay(record), maxLength)
            } ?: PinStatus.SetupRequired
        }
    }

    override suspend fun enroll(pin: CharArray) {
        try {
            withContext(dispatcher) {
                mutex.withLock {
                    require(PinPolicy.isValid(pin))
                    check(store.read() == null) { "PIN is already configured" }
                    store.write(PinRecord(hasher.create(pin), pinLength = pin.size))
                }
            }
        } finally {
            pin.fill('\u0000')
        }
    }

    override suspend fun unlock(pin: CharArray): UnlockResult = try {
        withContext(dispatcher) {
            mutex.withLock {
                val record = checkNotNull(store.read()) { "PIN is not configured" }
                val remaining = remainingDelay(record)
                if (remaining > 0) return@withLock UnlockResult.Rejected(remaining)
                val ownerMatches = PinPolicy.isValidForUnlock(pin) && hasher.matches(pin, record.verifier)
                val matches = ownerMatches || (PinPolicy.isValidForUnlock(pin) && staffCredentials().any { staff -> hasher.matches(pin, com.example.khaata.core.security.PinVerifier(staff.salt, staff.digest)) })
                if (matches) {
                    // Persist reset before granting access. Failed storage writes fail closed.
                    store.write(PinRecord(record.verifier, pinLength = if (ownerMatches) pin.size else record.pinLength))
                    UnlockResult.Unlocked
                } else {
                    val failures = (record.failures + 1).coerceAtMost(10)
                    val delay = PinPolicy.delayAfterFailure(failures)
                    store.write(PinRecord(record.verifier, failures, nowMillis() + delay, record.pinLength))
                    UnlockResult.Rejected(delay)
                }
            }
        }
    } finally {
        pin.fill('\u0000')
    }

    override suspend fun pinInUse(pin: CharArray): Boolean = withContext(dispatcher) {
        mutex.withLock {
            val record = checkNotNull(store.read())
            hasher.matches(pin, record.verifier) || staffCredentials().any { hasher.matches(pin, com.example.khaata.core.security.PinVerifier(it.salt, it.digest)) }
        }
    }

    override suspend fun resetAfterBiometric(pin: CharArray) {
        try {
            withContext(dispatcher) {
                mutex.withLock {
                    require(PinPolicy.isValid(pin))
                    checkNotNull(store.read()) { "PIN is not configured" }
                    if (staffCredentials().any { hasher.matches(pin, com.example.khaata.core.security.PinVerifier(it.salt, it.digest)) }) throw PinAlreadyUsedException()
                    store.write(PinRecord(hasher.create(pin), pinLength = pin.size))
                }
            }
        } finally { pin.fill('\u0000') }
    }

    private fun remainingDelay(record: PinRecord): Long =
        (record.retryAtMillis - nowMillis()).coerceIn(0, 300_000)
}
