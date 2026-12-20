package com.example.tamisknits.models

import java.util.Collections.emptyList
import java.util.Collections.emptyMap


data class Orders(
    val orderId: String = "",
    val clientId: String = "",
    val deliveryId: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val totalPrice: Double = 0.0,
    val status: String = "pending",
    val shippingAddress: Map<String, String> = emptyMap(),
    val isCustomOrder: Boolean = false,
    // Set by the assigned driver when a delivery runs into trouble; an admin clears it.
    val deliveryIssue: String = "",
    // Promo code used at checkout ("" if none) and the percentage it gave (0.0 if none).
    val promoCode: String = "",
    val discountPercentage: Double = 0.0,
    // True while the order's quantities are taken out of ProductVariant.stock (set when an admin
    // confirms it, cleared when it goes back to pending or is cancelled). Missing = false.
    val stockDeducted: Boolean = false,
    // Set on orders created by accepting a custom request quote (CustomizationRequests id).
    val customRequestId: String = "",
    // Timestamps in millis (0 = not set). deliveredAt is set when the order is marked delivered.
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val deliveredAt: Long = 0L
)
