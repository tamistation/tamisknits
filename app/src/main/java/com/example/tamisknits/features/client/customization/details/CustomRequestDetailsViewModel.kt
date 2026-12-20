package com.example.tamisknits.features.client.customization.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.tamisknits.features.client.checkout.CheckoutField
import com.example.tamisknits.features.client.common.ClientUserUseCase
import com.example.tamisknits.features.client.customization.CustomizationUseCase
import com.example.tamisknits.features.client.navigation.ClientRoute
import com.example.tamisknits.models.ClientResult
import com.example.tamisknits.models.CustomizationStatuses
import com.example.tamisknits.models.SavedAddress
import com.example.tamisknits.models.dataOrNull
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
    private val useCase: CustomizationUseCase,
    private val userUseCase: ClientUserUseCase
) : ViewModel() {

    private val requestId = savedStateHandle.toRoute<ClientRoute.CustomRequestDetails>().requestId
    private val uid = userUseCase.currentUid

    private val _uiState = MutableStateFlow(CustomRequestDetailsUiState())
    val uiState: StateFlow<CustomRequestDetailsUiState> = _uiState.asStateFlow()

    private var listenerJob: Job? = null
    private var orderJob: Job? = null
    private var listenedOrderId: String? = null
    private var sheetDataJob: Job? = null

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
                        val request = result.data?.request
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = null,
                                isOffline = result.isFromCache,
                                request = result.data,
                                canPlaceOrder = request != null && useCase.canPlaceOrder(request),
                                pricing = request?.takeIf { r -> r.quotedPrice > 0.0 }
                                    ?.let(useCase::customOrderPricing)
                            )
                        }
                        val productId = request?.productId.orEmpty()
                        if (previous == null && productId.isNotBlank()) loadProductName(productId)
                        listenToOrder(request?.orderId.orEmpty())
                    }
                }
            }
        }
    }

    // The linked order, live, so a cancellation shows straight away.
    private fun listenToOrder(orderId: String) {
        if (orderId == listenedOrderId) return
        listenedOrderId = orderId
        orderJob?.cancel()
        if (orderId.isBlank()) {
            _uiState.update { it.copy(order = null) }
            return
        }
        orderJob = viewModelScope.launch {
            useCase.getOrder(orderId).collect { result ->
                if (result is ClientResult.Success) _uiState.update { it.copy(order = result.data) }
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

    // ---- Decline ----

    fun askDecline() = _uiState.update { it.copy(confirmAccept = false) }

    fun dismissRespond() = _uiState.update { it.copy(confirmAccept = null) }

    fun confirmRespond() {
        if (_uiState.value.confirmAccept != false) return
        if (_uiState.value.request?.status != CustomizationStatuses.QUOTED) {
            _uiState.update { it.copy(confirmAccept = null) }
            return
        }
        _uiState.update { it.copy(isResponding = true, confirmAccept = null) }
        useCase.respondToQuote(
            requestId,
            accept = false,
            onSuccess = {
                _uiState.update { it.copy(isResponding = false, message = "Quote declined") }
            },
            onFailure = { error ->
                _uiState.update { it.copy(isResponding = false, message = error) }
            }
        )
    }

    // ---- Accept quote / place this order sheet ----

    fun openOrderSheet() {
        if (!_uiState.value.canPlaceOrder) return
        startSheetData()
        _uiState.update { it.copy(orderSheet = OrderSheetState()) }
    }

    fun dismissOrderSheet() {
        if (_uiState.value.orderSheet?.isPlacing == true) return
        _uiState.update { it.copy(orderSheet = null) }
    }

    // Saved addresses and profile (name / phone defaults), loaded once the sheet is first opened.
    private fun startSheetData() {
        if (sheetDataJob != null) return
        sheetDataJob = viewModelScope.launch {
            launch {
                useCase.getAddresses(uid).collect { result ->
                    if (result is ClientResult.Loading) return@collect
                    _uiState.update {
                        it.copy(addresses = result.dataOrNull.orEmpty(), addressesLoaded = true)
                    }
                }
            }
            launch {
                userUseCase.getProfile().collect { result ->
                    val user = result.dataOrNull ?: return@collect
                    _uiState.update { it.copy(profileName = user.name, profilePhone = user.phone) }
                }
            }
        }
    }

    private fun updateSheet(change: (OrderSheetState) -> OrderSheetState) {
        _uiState.update { state ->
            state.orderSheet?.let { state.copy(orderSheet = change(it)) } ?: state
        }
    }

    fun selectAddress(addressId: String) = updateSheet {
        it.copy(
            selectedAddressId = addressId,
            isAddingNewAddress = false,
            phone = null,
            fieldErrors = emptyMap()
        )
    }

    fun startNewAddress() = updateSheet {
        it.copy(isAddingNewAddress = true, phone = null, fieldErrors = emptyMap())
    }

    fun cancelNewAddress() = updateSheet {
        it.copy(isAddingNewAddress = false, phone = null, fieldErrors = emptyMap())
    }

    fun onAddressFormChange(form: SavedAddress) = updateSheet {
        it.copy(addressForm = form, fieldErrors = emptyMap())
    }

    fun onSaveNewAddressChange(save: Boolean) = updateSheet { it.copy(saveNewAddress = save) }

    fun onPhoneChange(phone: String) = updateSheet {
        it.copy(phone = phone, fieldErrors = it.fieldErrors - CheckoutField.PHONE)
    }

    fun placeOrder() {
        val state = _uiState.value
        val sheet = state.orderSheet ?: return
        if (sheet.isPlacing) return
        val request = state.request?.request ?: return
        if (!useCase.canPlaceOrder(request)) {
            _uiState.update {
                it.copy(
                    orderSheet = null,
                    message = "This quote can't be ordered anymore"
                )
            }
            return
        }
        // Firestore only confirms a write once the server has it (same as checkout).
        if (state.isOffline) {
            _uiState.update { it.copy(message = "You're offline. Reconnect to place your order.") }
            return
        }
        val view = state.sheetView(sheet)
        val address = if (view.isAddingNewAddress) view.addressForm else view.selectedAddress
        if (address == null) {
            _uiState.update { it.copy(message = "Please add a delivery address") }
            return
        }
        val errors = useCase.validate(address, view.phone)
        if (errors.isNotEmpty()) {
            updateSheet {
                it.copy(
                    fieldErrors = errors,
                    isAddingNewAddress = view.isAddingNewAddress || errors.keys.any { key -> key != CheckoutField.PHONE }
                )
            }
            return
        }

        updateSheet { it.copy(isPlacing = true, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            // The linked product's name for the order line; fetched now if it hasn't loaded yet.
            val productName = state.productName
                ?: request.productId.takeIf { it.isNotBlank() }
                    ?.let { useCase.getProduct(it)?.name }
            useCase.placeCustomOrder(
                clientId = uid,
                request = request,
                productName = productName,
                address = address,
                phone = view.phone,
                onSuccess = {
                    // Address saved only once the order exists, like checkout.
                    if (view.isAddingNewAddress && sheet.saveNewAddress) {
                        useCase.saveAddress(
                            uid,
                            address.copy(
                                phone = view.phone.trim(),
                                isDefault = state.addresses.isEmpty()
                            )
                        )
                    }
                    _uiState.update {
                        it.copy(
                            orderSheet = null,
                            message = "Order placed. We'll start making your bag soon!"
                        )
                    }
                },
                onFailure = { error ->
                    updateSheet { it.copy(isPlacing = false) }
                    _uiState.update { it.copy(message = error) }
                }
            )
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    override fun onCleared() {
        // Cancelling the jobs removes the snapshot listeners (awaitClose).
        listenerJob?.cancel()
        orderJob?.cancel()
        sheetDataJob?.cancel()
        super.onCleared()
    }
}
