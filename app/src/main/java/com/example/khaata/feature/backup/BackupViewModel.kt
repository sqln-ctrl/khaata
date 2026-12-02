package com.example.khaata.feature.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.data.repository.BackupRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

enum class BackupAction { Export, Restore }
data class BackupState(val busy: Boolean = false, val pending: Pair<BackupAction, Uri>? = null, val message: String? = null, val error: Boolean = false, val lastCompleted: BackupAction? = null)

class BackupViewModel(private val repository: BackupRepository) : ViewModel() {
    val state = MutableStateFlow(BackupState())
    fun selected(action: BackupAction, uri: Uri?) {
        if (uri != null && !state.value.busy) state.value = BackupState(pending = action to uri)
    }
    fun clearMessage() { state.value = state.value.copy(message = null, error = false) }
    fun acknowledgeCompletion() { state.value = state.value.copy(lastCompleted = null) }
    fun runPending() {
        val pending = state.value.pending ?: return
        if (state.value.busy) return
        state.value = BackupState(busy = true)
        viewModelScope.launch {
            try {
                when (pending.first) { BackupAction.Export -> repository.export(pending.second); BackupAction.Restore -> repository.restore(pending.second) }
                state.value = BackupState(message = if (pending.first == BackupAction.Export) "Backup saved." else "Backup restored.", lastCompleted = pending.first)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { state.value = BackupState(message = if (pending.first == BackupAction.Export) "Backup could not be saved. Check the destination and project photos." else "Backup could not be restored. Check the file and available storage.", error = true) }
        }
    }
}
