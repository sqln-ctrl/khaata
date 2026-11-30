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

sealed interface PinStatus {
    data object SetupRequired : PinStatus
    data class Locked(val retryAfterMillis: Long = 0) : PinStatus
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
}

class OfflinePinRepository(
    private val store: PinStore,
    private val hasher: PinHasher,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : PinRepository {
    private val mutex = Mutex()

    override suspend fun status(): PinStatus = withContext(dispatcher) {
        mutex.withLock {
            store.read()?.let { PinStatus.Locked(remainingDelay(it)) } ?: PinStatus.SetupRequired
        }
    }

    override suspend fun enroll(pin: CharArray) {
        try {
            withContext(dispatcher) {
                mutex.withLock {
                    require(PinPolicy.isValid(pin))
                    check(store.read() == null) { "PIN is already configured" }
                    store.write(PinRecord(hasher.create(pin)))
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
                if (PinPolicy.isValid(pin) && hasher.matches(pin, record.verifier)) {
                    // Persist reset before granting access. Failed storage writes fail closed.
                    store.write(PinRecord(record.verifier))
                    UnlockResult.Unlocked
                } else {
                    val failures = (record.failures + 1).coerceAtMost(10)
                    val delay = PinPolicy.delayAfterFailure(failures)
                    store.write(PinRecord(record.verifier, failures, nowMillis() + delay))
                    UnlockResult.Rejected(delay)
                }
            }
        }
    } finally {
        pin.fill('\u0000')
    }

    private fun remainingDelay(record: PinRecord): Long =
        (record.retryAtMillis - nowMillis()).coerceIn(0, 300_000)
}
