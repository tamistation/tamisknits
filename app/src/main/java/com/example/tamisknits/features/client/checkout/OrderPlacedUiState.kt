package com.example.tamisknits.features.client.checkout

data class OrderPlacedUiState(
    val orderId: String = "",
    // True until the order document has loaded (or failed to).
    val isLoading: Boolean = true,
    val promoCode: String = "",
    val discountPercentage: Double = 0.0,
    val discountAmount: Double = 0.0,
    // The order's stored totalPrice: what the client will pay.
    val total: Double = 0.0
) {
    val shortId: String get() = orderId.take(8).uppercase()
    val hasDiscount: Boolean get() = promoCode.isNotBlank() && discountAmount > 0.0
}
