package com.example.tamisknits.features.admin.customrequests.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.tamisknits.features.admin.customrequests.CustomRequestsAdminUseCase
import com.example.tamisknits.models.CustomizationStatuses
import com.example.tamisknits.navigation.AdminRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class CustomRequestAdminDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val useCase: CustomRequestsAdminUseCase
) : ViewModel() {

    private val requestId = savedStateHandle.toRoute<AdminRoute.CustomRequestDetails>().requestId

    private val _uiState = MutableStateFlow(CustomRequestAdminDetailsUiState())
    val uiState: StateFlow<CustomRequestAdminDetailsUiState> = _uiState.asStateFlow()

    private var listenerJob: Job? = null
    private var orderJob: Job? = null
    private var listenedOrderId: String? = null

    init {
        listen()
    }

    private fun listen() {
        listenerJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        listenerJob = viewModelScope.launch {
            useCase.getRequest(requestId).collect { result ->
                result.onSuccess { request ->
                    val previous = _uiState.value.request
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            request = request
                        )
                    }
                    if (request != null && previous == null) loadExtras(
                        request.request.clientId,
                        request.request.productId
                    )
                    listenToOrder(request?.request?.orderId.orEmpty())
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Couldn't load request"
                        )
                    }
                }
            }
        }
    }

    private fun loadExtras(clientId: String, productId: String) {
        viewModelScope.launch {
            val client = useCase.getClient(clientId)
            _uiState.update { it.copy(client = client) }
        }
        viewModelScope.launch {
            val name = useCase.getProductName(productId)
            _uiState.update { it.copy(productName = name) }
        }
    }

    private fun listenToOrder(orderId: String) {
        if (orderId == listenedOrderId) return
        listenedOrderId = orderId
        orderJob?.cancel()
        if (orderId.isBlank()) {
            _uiState.update { it.copy(linkedOrder = null) }
            return
        }
        orderJob = viewModelScope.launch {
            useCase.getLinkedOrder(orderId).collect { order ->
                _uiState.update { it.copy(linkedOrder = order) }
            }
        }
    }

    fun retry() = listen()

    // ---- Quote sheet ----

    fun openQuoteSheet() {
        val data = _uiState.value.request?.request ?: return
        val isEdit = data.status == CustomizationStatuses.QUOTED
        _uiState.update {
            it.copy(
                quoteForm = if (isEdit) QuoteForm(
                    price = formatPrice(data.quotedPrice),
                    days = data.estimatedDays.toString(),
                    note = data.adminNote
                ) else QuoteForm()
            )
        }
    }

    fun onQuoteChange(form: QuoteForm) {
        _uiState.update { it.copy(quoteForm = form.copy(errors = emptyMap())) }
    }

    fun dismissQuoteSheet() = _uiState.update { it.copy(quoteForm = null) }

    fun submitQuote() {
        val form = _uiState.value.quoteForm ?: return
        val errors = useCase.validateQuote(form.price, form.days, form.note)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(quoteForm = form.copy(errors = errors)) }
            return
        }
        _uiState.update { it.copy(isSaving = true) }
        useCase.sendQuote(
            requestId,
            price = form.price.trim().toDouble(),
            days = form.days.trim().toInt(),
            note = form.note,
            onSuccess = {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        quoteForm = null,
                        message = "Quote sent"
                    )
                }
            },
            onFailure = ::onFailure
        )
    }

    // ---- Reject ----

    fun openReject() = _uiState.update { it.copy(rejectNote = "", rejectError = null) }

    fun onRejectNoteChange(note: String) =
        _uiState.update { it.copy(rejectNote = note, rejectError = null) }

    fun dismissReject() = _uiState.update { it.copy(rejectNote = null, rejectError = null) }

    fun confirmReject() {
        val note = _uiState.value.rejectNote ?: return
        useCase.validateRejectNote(note)?.let { error ->
            _uiState.update { it.copy(rejectError = error) }
            return
        }
        _uiState.update { it.copy(isSaving = true) }
        useCase.reject(
            requestId,
            note,
            onSuccess = {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        rejectNote = null,
                        message = "Request rejected"
                    )
                }
            },
            onFailure = ::onFailure
        )
    }

    // ---- Start making / mark completed ----

    fun askAction(action: AdminRequestAction) = _uiState.update { it.copy(pendingAction = action) }

    fun dismissAction() = _uiState.update { it.copy(pendingAction = null) }

    fun confirmAction() {
        val action = _uiState.value.pendingAction ?: return
        _uiState.update { it.copy(isSaving = true, pendingAction = null) }
        val onSuccess = {
            _uiState.update {
                it.copy(
                    isSaving = false,
                    message = if (action == AdminRequestAction.START_MAKING) "Marked as in progress"
                    else "Marked as completed"
                )
            }
        }
        when (action) {
            AdminRequestAction.START_MAKING -> useCase.startMaking(
                requestId,
                onSuccess,
                ::onFailure
            )

            AdminRequestAction.MARK_COMPLETED -> useCase.markCompleted(
                requestId,
                onSuccess,
                ::onFailure
            )
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    private fun onFailure(error: String) {
        _uiState.update { it.copy(isSaving = false, message = error) }
    }

    private fun formatPrice(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format(
            Locale.US,
            "%.2f",
            value
        )

    override fun onCleared() {
        listenerJob?.cancel() // removes the snapshot listeners (awaitClose)
        orderJob?.cancel()
        super.onCleared()
    }
}
