package com.example.tamisknits.features.client.checkout

import com.example.tamisknits.models.CartLine
import com.example.tamisknits.models.OrderPricingDto
import com.example.tamisknits.models.PaymentMethods
import com.example.tamisknits.models.PromoCode
import com.example.tamisknits.models.SavedAddress

enum class CheckoutField { FULL_NAME, PHONE, STREET, CITY }

// What OrderPlacedPage needs to show the discount without reloading the order.
data class PlacedOrder(
    val orderId: String,
    val promoCode: String = "",
    val discountPercentage: Double = 0.0,
    val discountAmount: Double = 0.0,
    val total: Double = 0.0
)

data class CheckoutUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isOffline: Boolean = false,
    val lines: List<CartLine> = emptyList(),
    val pricing: OrderPricingDto? = null,
    val addresses: List<SavedAddress> = emptyList(),
    val selectedAddressId: String? = null,
    val isAddingNewAddress: Boolean = false,
    val addressForm: SavedAddress = SavedAddress(),
    val saveNewAddress: Boolean = true,
    val phone: String = "",
    val paymentMethod: String = PaymentMethods.CASH_ON_DELIVERY,
    val orderNotes: String = "",
    val fieldErrors: Map<CheckoutField, String> = emptyMap(),
    val isPlacingOrder: Boolean = false,
    val placedOrder: PlacedOrder? = null,
    val message: String? = null,
    // Promo code
    val promoInput: String = "",
    val appliedPromo: PromoCode? = null,
    val isApplyingPromo: Boolean = false,
    val promoError: String? = null,
    // Set when an applied code stops qualifying (cart dropped under its minimum); no discount then.
    val promoWarning: String? = null
) {
    val selectedAddress: SavedAddress?
        get() = addresses.find { it.addressId == selectedAddressId }

    val hasIssues: Boolean
        get() = lines.any { !it.isAvailable || it.exceedsStock }

    val itemCount: Int
        get() = lines.sumOf { it.item.quantity }
}
