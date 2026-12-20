package com.example.tamisknits.features.admin.promocodes.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tamisknits.features.admin.promocodes.PromoCodesAdminUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PromoCodesAdminViewModel @Inject constructor(
    private val useCase: PromoCodesAdminUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PromoCodesAdminUiState())
    val uiState: StateFlow<PromoCodesAdminUiState> = _uiState.asStateFlow()

    private var listenerJob: Job? = null

    init {
        listen()
    }

    private fun listen() {
        listenerJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        listenerJob = viewModelScope.launch {
            useCase.getPromoCodes().collect { result ->
                result.onSuccess { codes ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            codes = codes
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Couldn't load discount codes"
                        )
                    }
                }
            }
        }
    }

    fun retry() = listen()

    override fun onCleared() {
        listenerJob?.cancel() // removes the snapshot listener (awaitClose)
        super.onCleared()
    }
}
