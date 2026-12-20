package com.example.tamisknits.features.client.customization.details

import com.example.tamisknits.features.client.checkout.CheckoutField
import com.example.tamisknits.models.ClientCustomizationRequest
import com.example.tamisknits.models.ClientOrder
import com.example.tamisknits.models.OrderPricingDto
import com.example.tamisknits.models.OrderStatuses
import com.example.tamisknits.models.SavedAddress

data class CustomRequestDetailsUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isOffline: Boolean = false,
    val request: ClientCustomizationRequest? = null,
    val productName: String? = null,
    val isResponding: Boolean = false,
    // Only the decline confirmation uses this now (accepting opens the order sheet): false = decline.
    val confirmAccept: Boolean? = null,
    val message: String? = null,
    // Quote -> order: shown when the quote can be turned into an order (see canPlaceOrder).
    val canPlaceOrder: Boolean = false,
    val pricing: OrderPricingDto? = null,
    // The order created from this request (live), null until it exists / has loaded.
    val order: ClientOrder? = null,
    // Saved addresses + profile defaults for the order sheet.
    val addresses: List<SavedAddress> = emptyList(),
    val addressesLoaded: Boolean = false,
    val profileName: String = "",
    val profilePhone: String = "",
    // null = the place order sheet is closed
    val orderSheet: OrderSheetState? = null
) {
    val isOrderCancelled: Boolean
        get() = order?.order?.status == OrderStatuses.CANCELLED
}

// What the client changed in the sheet; unset fields fall back to saved data (same as checkout).
data class OrderSheetState(
    val selectedAddressId: String? = null,
    val isAddingNewAddress: Boolean = false,
    val addressForm: SavedAddress = SavedAddress(label = "Home"),
    val saveNewAddress: Boolean = true,
    val phone: String? = null,
    val fieldErrors: Map<CheckoutField, String> = emptyMap(),
    val isPlacing: Boolean = false
)

// The effective values the sheet shows, after applying the saved defaults.
data class OrderSheetView(
    val selectedAddressId: String?,
    val selectedAddress: SavedAddress?,
    val isAddingNewAddress: Boolean,
    val addressForm: SavedAddress,
    val phone: String
)

fun CustomRequestDetailsUiState.sheetView(sheet: OrderSheetState): OrderSheetView {
    val selectedId = sheet.selectedAddressId
        ?.takeIf { id -> addresses.any { it.addressId == id } }
        ?: addresses.firstOrNull { it.isDefault }?.addressId
        ?: addresses.firstOrNull()?.addressId
    val selected = addresses.find { it.addressId == selectedId }
    val isAddingNew = sheet.isAddingNewAddress || (addressesLoaded && addresses.isEmpty())
    val phone = sheet.phone
        ?: selected?.phone?.takeIf { !isAddingNew && it.isNotBlank() }
        ?: profilePhone
    val form = if (sheet.addressForm.fullName.isBlank() && profileName.isNotBlank()) {
        sheet.addressForm.copy(fullName = profileName)
    } else sheet.addressForm
    return OrderSheetView(selectedId, selected, isAddingNew, form, phone)
}
