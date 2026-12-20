package com.example.tamisknits.features.admin.promocodes.list

import com.example.tamisknits.models.PromoCode

data class PromoCodesAdminUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    // Newest first (sorted by the repository).
    val codes: List<PromoCode> = emptyList()
)
