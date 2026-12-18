package com.example.tamisknits.features.client.customization.details

import com.example.tamisknits.models.ClientCustomizationRequest

data class CustomRequestDetailsUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isOffline: Boolean = false,
    val request: ClientCustomizationRequest? = null,
    val productName: String? = null,
    val isResponding: Boolean = false,
    // true = accept, false = decline, null = no dialog
    val confirmAccept: Boolean? = null,
    val message: String? = null
)
