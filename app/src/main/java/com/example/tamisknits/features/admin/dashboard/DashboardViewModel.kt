package com.example.tamisknits.features.admin.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val useCase: DashboardUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val period = MutableStateFlow(DashboardPeriod.WEEK)

    // Re-evaluates "today" / greeting once a minute, so the numbers roll over at midnight.
    private val clock = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000)
        }
    }

    private var listenerJob: Job? = null

    init {
        listen()
    }

    private fun listen() {
        listenerJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        listenerJob = viewModelScope.launch {
            combine(useCase.observeData(), period, clock) { data, period, now ->
                DashboardUiState(
                    isLoading = false,
                    greeting = useCase.greeting(now),
                    dateLabel = useCase.dateLabel(now),
                    period = period,
                    stats = useCase.buildStats(data, period, now)
                )
            }
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Couldn't load the dashboard"
                        )
                    }
                }
                .collect { state ->
                    _uiState.update { current ->
                        // Keep the tapped bar only while the period (and so the bars) stay the same.
                        state.copy(selectedBar = current.selectedBar.takeIf { current.period == state.period })
                    }
                }
        }
    }

    fun onPeriodSelected(newPeriod: DashboardPeriod) {
        period.value = newPeriod
    }

    fun onBarSelected(index: Int?) {
        _uiState.update { it.copy(selectedBar = if (it.selectedBar == index) null else index) }
    }

    fun retry() = listen()

    override fun onCleared() {
        listenerJob?.cancel() // removes all snapshot listeners (awaitClose)
        super.onCleared()
    }
}
