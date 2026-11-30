package com.example.khaata.feature.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.core.security.PinPolicy
import com.example.khaata.data.repository.PinRepository
import com.example.khaata.data.repository.PinStatus
import com.example.khaata.data.repository.UnlockResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class LockMode { Loading, Create, Confirm, Unlock, Unlocked, StorageError }
enum class PinError { TooShort, Mismatch, Incorrect }

data class LockUiState(
    val mode: LockMode = LockMode.Loading,
    val digitCount: Int = 0,
    val busy: Boolean = false,
    val retrySeconds: Int = 0,
    val error: PinError? = null,
)

class LockViewModel(private val repository: PinRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(LockUiState())
    val state = mutableState.asStateFlow()
    // Never put PIN digits or an authenticated session in SavedStateHandle / rememberSaveable.
    private var digits = CharArray(0)
    private var firstPin = CharArray(0)
    private var operation: Job? = null
    private var countdown: Job? = null
    private var generation = 0

    init { lock() }

    fun digit(value: Char) {
        val current = state.value
        if (current.mode !in inputModes || current.busy || current.retrySeconds > 0 ||
            value !in '0'..'9' || digits.size == PinPolicy.MAX_LENGTH) return
        replaceDigits(digits + value)
        mutableState.value = current.copy(digitCount = digits.size, error = null)
    }

    fun backspace() {
        val current = state.value
        if (current.busy || digits.isEmpty()) return
        replaceDigits(digits.copyOf(digits.size - 1))
        mutableState.value = current.copy(digitCount = digits.size, error = null)
    }

    fun startOver() {
        if (state.value.mode != LockMode.Confirm || state.value.busy) return
        clearSecrets()
        mutableState.value = LockUiState(LockMode.Create)
    }

    fun submit() {
        val current = state.value
        if (current.mode !in inputModes || current.busy || current.retrySeconds > 0) return
        if (!PinPolicy.isValid(digits)) {
            mutableState.value = current.copy(error = PinError.TooShort)
            return
        }
        if (current.mode == LockMode.Create) {
            firstPin.fill('\u0000')
            firstPin = digits.copyOf()
            replaceDigits(CharArray(0))
            mutableState.value = LockUiState(LockMode.Confirm)
            return
        }
        if (current.mode == LockMode.Confirm && !digits.contentEquals(firstPin)) {
            replaceDigits(CharArray(0))
            mutableState.value = current.copy(digitCount = 0, error = PinError.Mismatch)
            return
        }
        val submitted = digits.copyOf()
        clearSecrets()
        val requestGeneration = generation
        mutableState.value = current.copy(busy = true, digitCount = 0, error = null)
        operation = viewModelScope.launch {
            try {
                val result = if (current.mode == LockMode.Confirm) {
                    repository.enroll(submitted)
                    UnlockResult.Unlocked
                } else repository.unlock(submitted)
                // A completion from before backgrounding can never unlock the new session.
                if (requestGeneration != generation) return@launch
                when (result) {
                    UnlockResult.Unlocked -> mutableState.value = LockUiState(LockMode.Unlocked)
                    is UnlockResult.Rejected -> {
                        mutableState.value = LockUiState(LockMode.Unlock, error = PinError.Incorrect)
                        startCountdown(result.retryAfterMillis)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (requestGeneration == generation) {
                    mutableState.value = LockUiState(LockMode.StorageError)
                }
            } finally {
                submitted.fill('\u0000')
            }
        }
    }

    /** Cold starts and leaving the foreground always require authentication again. */
    fun lock() {
        generation++
        operation?.cancel()
        countdown?.cancel()
        clearSecrets()
        mutableState.value = LockUiState()
        val requestGeneration = generation
        operation = viewModelScope.launch {
            try {
                val status = repository.status()
                if (requestGeneration != generation) return@launch
                when (status) {
                    PinStatus.SetupRequired -> mutableState.value = LockUiState(LockMode.Create)
                    is PinStatus.Locked -> {
                        mutableState.value = LockUiState(LockMode.Unlock)
                        startCountdown(status.retryAfterMillis)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (requestGeneration == generation) mutableState.value = LockUiState(LockMode.StorageError)
            }
        }
    }

    private fun startCountdown(milliseconds: Long) {
        countdown?.cancel()
        val seconds = ((milliseconds + 999) / 1000).toInt()
        mutableState.value = state.value.copy(retrySeconds = seconds)
        if (seconds == 0) return
        countdown = viewModelScope.launch {
            repeat(seconds) {
                delay(1000)
                mutableState.value = state.value.copy(retrySeconds = (state.value.retrySeconds - 1).coerceAtLeast(0))
            }
        }
    }

    private fun replaceDigits(replacement: CharArray) {
        digits.fill('\u0000')
        digits = replacement
    }

    private fun clearSecrets() {
        replaceDigits(CharArray(0))
        firstPin.fill('\u0000')
        firstPin = CharArray(0)
    }

    override fun onCleared() { clearSecrets() }

    private companion object {
        val inputModes = setOf(LockMode.Create, LockMode.Confirm, LockMode.Unlock)
    }
}
