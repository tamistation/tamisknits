package com.example.tamisknits.features.admin.promocodes.edit

import com.example.tamisknits.features.admin.promocodes.PromoCodeForm
import com.example.tamisknits.features.admin.promocodes.PromoField

data class PromoCodeEditUiState(
    // false = creating a new code (the code itself can only be typed then).
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val form: PromoCodeForm = PromoCodeForm(),
    val usedCount: Int = 0,
    val fieldErrors: Map<PromoField, String> = emptyMap(),
    val showDatePicker: Boolean = false,
    val isSaving: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val isDeleting: Boolean = false,
    // Set once saved or deleted, so the page can close.
    val isDone: Boolean = false,
    val message: String? = null
) {
    val isBusy: Boolean get() = isSaving || isDeleting
}
