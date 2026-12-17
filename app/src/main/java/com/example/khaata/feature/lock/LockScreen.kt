package com.example.khaata.feature.lock

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.khaata.R
import com.example.khaata.core.designsystem.KhaataDeepGreen
import com.example.khaata.core.designsystem.ConstructionBackdrop

@Composable
fun LockScreen(
    state: LockUiState,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
    onStartOver: () -> Unit,
    onRetry: () -> Unit,
    biometricConfigured: Boolean,
    biometricMessage: String?,
    onBiometricUnlock: () -> Unit,
    onBiometricReset: () -> Unit,
) {
    BackHandler(state.mode == LockMode.Confirm && !state.busy, onStartOver)
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) {
            ConstructionBackdrop()
            Column(
                Modifier.widthIn(max = 420.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge,
                    color = KhaataDeepGreen)
                Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                when (state.mode) {
                    LockMode.Loading -> CircularProgressIndicator(Modifier.testTag("lock_loading"))
                    LockMode.StorageError -> {
                        Text(stringResource(R.string.lock_storage_error_title), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.lock_storage_error), textAlign = TextAlign.Center)
                        Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                    }
                    LockMode.Unlocked -> Unit
                    else -> {
                        Text(if (state.changingPin && state.mode == LockMode.Unlock) "Enter current PIN" else stringResource(when (state.mode) {
                            LockMode.Create -> R.string.create_pin
                            LockMode.Confirm -> R.string.confirm_pin
                            else -> R.string.unlock_khaata
                        }), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.testTag("lock_title"))
                        Text(if (state.mode == LockMode.Unlock) "Enter your 4-digit PIN, or your existing PIN if it is longer." else stringResource(if (state.mode == LockMode.Confirm) R.string.confirm_pin_hint else R.string.pin_hint),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val countDescription = stringResource(R.string.pin_digit_count, state.digitCount)
                        Row(
                            Modifier.height(32.dp).clearAndSetSemantics { contentDescription = countDescription },
                            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(maxOf(4, state.digitCount)) { index ->
                                Box(Modifier.size(12.dp).background(
                                    if (index < state.digitCount) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant, CircleShape))
                            }
                        }
                        val message = when {
                            state.busy -> stringResource(R.string.checking_pin)
                            state.retrySeconds > 0 -> stringResource(R.string.pin_retry_delay, state.retrySeconds)
                            state.error == PinError.TooShort -> stringResource(R.string.pin_too_short)
                            state.error == PinError.Mismatch -> stringResource(R.string.pin_mismatch)
                            state.error == PinError.Incorrect -> stringResource(R.string.pin_incorrect)
                            state.error == PinError.AlreadyUsed -> "That PIN is already used by staff. Choose another."
                            else -> ""
                        }
                        Text(message, modifier = Modifier.height(48.dp).semantics { liveRegion = LiveRegionMode.Polite },
                            color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                        val enabled = !state.busy && state.retrySeconds == 0
                        // A local keypad avoids IME learning, clipboard and autofill of PIN digits.
                        listOf("123", "456", "789").forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { digit ->
                                    TextButton(onClick = { onDigit(digit) }, enabled = enabled,
                                        modifier = Modifier.weight(1f).height(56.dp).testTag("key_$digit")) {
                                        Text(digit.toString(), style = MaterialTheme.typography.headlineSmall)
                                    }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { onDigit('0') }, enabled = enabled,
                                modifier = Modifier.weight(1f).height(56.dp).testTag("key_0")) {
                                Text("0", style = MaterialTheme.typography.headlineSmall)
                            }
                            TextButton(onClick = onBackspace, enabled = enabled && state.digitCount > 0,
                                modifier = Modifier.weight(1f).height(56.dp).testTag("pin_delete")) {
                                Text(stringResource(R.string.delete_digit))
                            }
                        }
                        Button(onClick = onSubmit, enabled = enabled,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pin_submit")) {
                            Text(stringResource(when (state.mode) {
                                LockMode.Create -> R.string.continue_label
                                LockMode.Confirm -> R.string.save_pin
                                else -> R.string.unlock
                            }))
                        }
                        if (state.mode == LockMode.Confirm) {
                            TextButton(onClick = onStartOver, enabled = !state.busy) {
                                Text(stringResource(R.string.choose_different_pin))
                            }
                        }
                        if (state.mode == LockMode.Unlock && biometricConfigured && !state.changingPin) {
                            TextButton(onClick = onBiometricUnlock, enabled = !state.busy) { Text("Unlock with biometrics") }
                            TextButton(onClick = onBiometricReset, enabled = !state.busy) { Text("Reset PIN with biometrics") }
                        }
                        if (biometricMessage != null) Text(biometricMessage, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        Text(stringResource(R.string.pin_recovery_note), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
