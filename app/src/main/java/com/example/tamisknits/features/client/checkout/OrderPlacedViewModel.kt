package com.example.tamisknits.features.client.checkout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.tamisknits.features.client.navigation.ClientRoute
import com.example.tamisknits.features.client.orders.OrdersUseCase
import com.example.tamisknits.models.ClientResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// Loads the just-placed order so the promo code, discount and total come from the order document
// (the route only carries the orderId). The listener lives in viewModelScope, so it is removed
// when the ViewModel is cleared.
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OrderPlacedViewModel @Inject constructor(
    private val useCase: OrdersUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val orderId = savedStateHandle.toRoute<ClientRoute.OrderPlaced>().orderId

    val uiState: StateFlow<OrderPlacedUiState> = useCase.getOrder(orderId)
        .mapLatest { result ->
            when (result) {
                ClientResult.Loading -> OrderPlacedUiState(orderId = orderId)
                // The thank-you message doesn't depend on the order, so a failed load just
                // hides the price summary.
                is ClientResult.Error -> OrderPlacedUiState(orderId = orderId, isLoading = false)
                is ClientResult.Success -> {
                    val order = result.data
                    if (order == null) {
                        OrderPlacedUiState(orderId = orderId, isLoading = false)
                    } else {
                        val items = useCase.resolveItems(order)
                        val pricing =
                            useCase.calculatePricing(items, order.order.discountPercentage)
                        OrderPlacedUiState(
                            orderId = orderId,
                            isLoading = false,
                            promoCode = order.order.promoCode,
                            discountPercentage = order.order.discountPercentage,
                            discountAmount = pricing.discountAmount,
                            total = order.order.totalPrice
                        )
                    }
                }
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            OrderPlacedUiState(orderId = orderId)
        )
}
