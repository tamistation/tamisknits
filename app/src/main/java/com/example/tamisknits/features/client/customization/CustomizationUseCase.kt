package com.example.tamisknits.features.client.customization

import android.util.Patterns
import com.example.tamisknits.features.client.checkout.CheckoutField
import com.example.tamisknits.features.client.checkout.CheckoutUseCase
import com.example.tamisknits.features.pricing.PricingUseCase
import com.example.tamisknits.models.ClientCustomizationRequest
import com.example.tamisknits.models.ClientOrder
import com.example.tamisknits.models.ClientProduct
import com.example.tamisknits.models.ClientResult
import com.example.tamisknits.models.CustomizationRequest
import com.example.tamisknits.models.CustomizationStatuses
import com.example.tamisknits.models.OrderItem
import com.example.tamisknits.models.OrderPricingDto
import com.example.tamisknits.models.PaymentMethods
import com.example.tamisknits.models.SavedAddress
import com.example.tamisknits.repository.ClientCustomizationRepository
import com.example.tamisknits.repository.ClientOrderRepository
import com.example.tamisknits.repository.ClientProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class CustomizationUseCase @Inject constructor(
    private val customizationRepository: ClientCustomizationRepository,
    private val productRepository: ClientProductRepository,
    private val orderRepository: ClientOrderRepository,
    // Accepting a quote places a real order: same addresses, validation and pricing as checkout.
    private val checkoutUseCase: CheckoutUseCase,
    private val pricingUseCase: PricingUseCase
) {
    fun getRequests(clientId: String): Flow<ClientResult<List<ClientCustomizationRequest>>> =
        customizationRepository.getRequests(clientId)

    fun getRequest(requestId: String): Flow<ClientResult<ClientCustomizationRequest?>> =
        customizationRepository.getRequest(requestId)

    fun respondToQuote(
        requestId: String,
        accept: Boolean,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) = customizationRepository.respondToQuote(requestId, accept, onSuccess, onFailure)

    fun getProducts(): Flow<ClientResult<List<ClientProduct>>> = productRepository.getProducts()

    // ---- Placing the order for an accepted quote ----

    fun getAddresses(clientId: String): Flow<ClientResult<List<SavedAddress>>> =
        checkoutUseCase.getAddresses(clientId)

    fun saveAddress(clientId: String, address: SavedAddress) =
        checkoutUseCase.saveAddress(clientId, address)

    fun validate(address: SavedAddress, phone: String): Map<CheckoutField, String> =
        checkoutUseCase.validate(address, phone)

    fun getOrder(orderId: String): Flow<ClientResult<ClientOrder?>> =
        orderRepository.getOrder(orderId)

    // Quoted -> place the order now; accepted earlier without an order (older requests) too.
    fun canPlaceOrder(request: CustomizationRequest): Boolean =
        request.orderId.isBlank() && request.quotedPrice > 0.0 && (
                request.status == CustomizationStatuses.QUOTED ||
                        request.status == CustomizationStatuses.ACCEPTED)

    // The single line of a custom order. No image is copied into the order.
    fun customOrderItem(request: CustomizationRequest, productName: String?): OrderItem = OrderItem(
        productId = request.productId,
        variantId = "",
        quantity = 1,
        name = if (productName.isNullOrBlank()) "Custom bag" else "Custom: $productName",
        imageUrl = "",
        size = request.sizePreference,
        color = request.colorPreference,
        price = request.quotedPrice
    )

    // Subtotal (the quote), delivery and total rows, exactly like checkout.
    fun customOrderPricing(request: CustomizationRequest): OrderPricingDto =
        pricingUseCase.calculatePricing(listOf(customOrderItem(request, null)))

    fun placeCustomOrder(
        clientId: String,
        request: CustomizationRequest,
        productName: String?,
        address: SavedAddress,
        phone: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) = orderRepository.placeCustomOrder(
        clientId = clientId,
        requestId = request.requestId,
        wasQuoted = request.status == CustomizationStatuses.QUOTED,
        item = customOrderItem(request, productName),
        // firestore.rules checks exactly this: quotedPrice + 5.0.
        totalPrice = request.quotedPrice + PricingUseCase.DELIVERY_FEE,
        shippingAddress = address.copy(phone = phone.trim()).toShippingAddress(),
        paymentMethod = PaymentMethods.CASH_ON_DELIVERY,
        orderNotes = request.details.trim(),
        onSuccess = onSuccess,
        onFailure = onFailure
    )

    suspend fun getProduct(productId: String): ClientProduct? {
        val result = productRepository.getProduct(productId).first { it !is ClientResult.Loading }
        return (result as? ClientResult.Success)?.data
    }

    fun submitRequest(
        request: CustomizationRequest,
        referenceLink: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) = customizationRepository.submitRequest(
        request,
        normalizeLink(referenceLink),
        onSuccess,
        onFailure
    )

    fun isValidLink(link: String): Boolean {
        val trimmed = link.trim()
        return trimmed.isEmpty() || Patterns.WEB_URL.matcher(normalizeLink(trimmed)).matches()
    }

    // People usually paste "instagram.com/p/..." without a scheme; store it as an openable URL.
    fun normalizeLink(link: String): String {
        val trimmed = link.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", true) || trimmed.startsWith(
                "https://",
                true
            )
        ) trimmed
        else "https://$trimmed"
    }
}
