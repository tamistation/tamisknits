package com.example.tamisknits.features.admin.customrequests.details

import com.example.tamisknits.features.admin.customrequests.QuoteField
import com.example.tamisknits.models.ClientCustomizationRequest
import com.example.tamisknits.models.Orders
import com.example.tamisknits.models.User

enum class AdminRequestAction { START_MAKING, MARK_COMPLETED }

data class QuoteForm(
    val price: String = "",
    val days: String = "",
    val note: String = "",
    val errors: Map<QuoteField, String> = emptyMap()
)

data class CustomRequestAdminDetailsUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val request: ClientCustomizationRequest? = null,
    val client: User? = null,
    val productName: String? = null,
    // The order created from this request, live; null until it exists / has loaded.
    val linkedOrder: Orders? = null,
    val isSaving: Boolean = false,
    val message: String? = null,
    // Send / edit quote sheet
    val quoteForm: QuoteForm? = null,
    // Reject dialog
    val rejectNote: String? = null,
    val rejectError: String? = null,
    // Start making / mark completed confirmation
    val pendingAction: AdminRequestAction? = null
) {
    val notFound: Boolean get() = !isLoading && errorMessage == null && request == null
}
