package com.example.tamisknits.features.admin.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    useCase: SettingsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val listenerJob: Job = viewModelScope.launch {
        useCase.pendingCustomRequestsCount().collect { count ->
            _uiState.update { it.copy(pendingCustomRequests = count) }
        }
    }

    override fun onCleared() {
        listenerJob.cancel() // removes the snapshot listener (awaitClose)
        super.onCleared()
    }
}
