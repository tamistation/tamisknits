package com.example.tamisknits.features.admin.customrequests.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tamisknits.features.admin.customrequests.CustomRequestsAdminUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CustomRequestsAdminViewModel @Inject constructor(
    private val useCase: CustomRequestsAdminUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomRequestsAdminUiState())
    val uiState: StateFlow<CustomRequestsAdminUiState> = _uiState.asStateFlow()

    private var listenerJob: Job? = null

    init {
        listen()
    }

    private fun listen() {
        listenerJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        listenerJob = viewModelScope.launch {
            useCase.getRequests().collect { result ->
                result.onSuccess { requests ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = null, requests = requests)
                    }
                    loadMissingNames(requests.map { it.request.clientId })
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Couldn't load custom requests"
                        )
                    }
                }
            }
        }
    }

    private fun loadMissingNames(clientIds: List<String>) {
        clientIds.distinct()
            .filter { it.isNotBlank() && it !in _uiState.value.clientNames }
            .forEach { clientId ->
                // Placeholder first so a fast second snapshot doesn't fetch the same user again.
                _uiState.update { it.copy(clientNames = it.clientNames + (clientId to "")) }
                viewModelScope.launch {
                    val name =
                        useCase.getClient(clientId)?.name?.ifBlank { null } ?: "Unknown client"
                    _uiState.update { it.copy(clientNames = it.clientNames + (clientId to name)) }
                }
            }
    }

    fun onTabSelected(tab: CustomRequestTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun retry() = listen()

    override fun onCleared() {
        listenerJob?.cancel() // removes the snapshot listener (awaitClose)
        super.onCleared()
    }
}
