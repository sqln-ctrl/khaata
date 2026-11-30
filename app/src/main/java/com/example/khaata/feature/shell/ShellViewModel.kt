package com.example.khaata.feature.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khaata.data.repository.FoundationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ShellState { Loading, Ready, StorageError }

class ShellViewModel(private val repository: FoundationRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ShellState.Loading)
    val state = mutableState.asStateFlow()
    init { initialize() }

    fun initialize() {
        mutableState.value = ShellState.Loading
        viewModelScope.launch {
            try {
                repository.initialize()
                mutableState.value = ShellState.Ready
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value = ShellState.StorageError
            }
        }
    }
}
