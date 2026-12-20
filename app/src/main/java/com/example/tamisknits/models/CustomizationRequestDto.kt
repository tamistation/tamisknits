package com.example.tamisknits.models


data class CustomizationRequest(
    val requestId: String = "",
    val clientId: String = "",
    val adminId: String = "",
    val productId: String = "",
    val details: String = "",
    val colorPreference: String = "",
    val sizePreference: String = "",
    val status: String = CustomizationStatuses.PENDING,
    // Set by the admin when quoting / rejecting
    val quotedPrice: Double = 0.0,
    val estimatedDays: Int = 0,
    val adminNote: String = "",
    // The order created when the client accepted the quote ("" = no order yet).
    val orderId: String = "",
    // Timestamps (millis, 0 = not set)
    val updatedAt: Long = 0L,
    val respondedAt: Long = 0L,
    val quotedAt: Long = 0L,
    val rejectedAt: Long = 0L,
    val startedAt: Long = 0L,
    val completedAt: Long = 0L
)
