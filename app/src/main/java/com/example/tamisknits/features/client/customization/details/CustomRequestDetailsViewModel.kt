package com.example.tamisknits.features.client.customization.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.tamisknits.features.client.customization.CustomizationUseCase
import com.example.tamisknits.features.client.navigation.ClientRoute
import com.example.tamisknits.models.ClientResult
import com.example.tamisknits.models.CustomizationStatuses
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CustomRequestDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val useCase: CustomizationUseCase
) : ViewModel() {

    private val requestId = savedStateHandle.toRoute<ClientRoute.CustomRequestDetails>().requestId

    private val _uiState = MutableStateFlow(CustomRequestDetailsUiState())
    val uiState: StateFlow<CustomRequestDetailsUiState> = _uiState.asStateFlow()

    private var listenerJob: Job? = null

    init {
        listen()
    }

    private fun listen() {
        listenerJob?.cancel()
        listenerJob = viewModelScope.launch {
            useCase.getRequest(requestId).collect { result ->
                when (result) {
                    ClientResult.Loading -> _uiState.update {
                        it.copy(
                            isLoading = true,
                            errorMessage = null
                        )
                    }

                    is ClientResult.Error -> _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }

                    is ClientResult.Success -> {
                        val previous = _uiState.value.request
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = null,
                                isOffline = result.isFromCache,
                                request = result.data
                            )
                        }
                        val productId = result.data?.request?.productId.orEmpty()
                        if (previous == null && productId.isNotBlank()) loadProductName(productId)
                    }
                }
            }
        }
    }

    private fun loadProductName(productId: String) {
        viewModelScope.launch {
            val name = useCase.getProduct(productId)?.name
            _uiState.update { it.copy(productName = name) }
        }
    }

    fun retry() = listen()

    fun askRespond(accept: Boolean) = _uiState.update { it.copy(confirmAccept = accept) }

    fun dismissRespond() = _uiState.update { it.copy(confirmAccept = null) }

    fun confirmRespond() {
        val accept = _uiState.value.confirmAccept ?: return
        if (_uiState.value.request?.status != CustomizationStatuses.QUOTED) {
            _uiState.update { it.copy(confirmAccept = null) }
            return
        }
        _uiState.update { it.copy(isResponding = true, confirmAccept = null) }
        useCase.respondToQuote(
            requestId,
            accept,
            onSuccess = {
                _uiState.update {
                    it.copy(
                        isResponding = false,
                        message = if (accept) "Quote accepted. We'll start soon!" else "Quote declined"
                    )
                }
            },
            onFailure = { error ->
                _uiState.update { it.copy(isResponding = false, message = error) }
            }
        )
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    override fun onCleared() {
        listenerJob?.cancel() // removes the snapshot listener (awaitClose)
        super.onCleared()
    }
}
