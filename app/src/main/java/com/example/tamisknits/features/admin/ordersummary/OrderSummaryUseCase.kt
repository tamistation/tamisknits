package com.example.tamisknits.features.admin.ordersummary

import com.example.tamisknits.features.pricing.PricingUseCase
import com.example.tamisknits.models.OrderItem
import com.example.tamisknits.models.OrderPricingDto
import com.example.tamisknits.models.Orders
import com.example.tamisknits.models.Products
import com.example.tamisknits.models.User
import com.example.tamisknits.models.UserTypeIds
import com.example.tamisknits.repository.OrderRepository
import com.example.tamisknits.repository.ProductRepository
import com.example.tamisknits.repository.UserRepository
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject

class OrderSummaryUseCase @Inject constructor(
    private val repository: OrderRepository,
    private val productRepository: ProductRepository,
    private val userRepository: UserRepository,
    private val pricingUseCase: PricingUseCase
) {

    fun getOrderById(
        orderId: String,
        onSuccess: (Orders) -> Unit,
        onFailure: (String) -> Unit
    ) {
        repository.getOrderById(orderId, onSuccess, onFailure)
    }

    // All delivery users (the picker only offers the active ones; see OrderSummaryState).
    fun getDrivers(
        onSuccess: (List<User>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        userRepository.getUsersByType(
            usertypeId = UserTypeIds.DELIVERY,
            onSuccess = onSuccess,
            onFailure = onFailure
        )
    }

    fun assignDriver(
        orderId: String,
        driverId: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        repository.assignDriverToOrder(
            orderId = orderId,
            driverId = driverId,
            onSuccess = onSuccess,
            onFailure = onFailure
        )
    }

    // Admins can write any Orders field; this just removes the driver's flag.
    fun clearDeliveryIssue(
        orderId: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        repository.updateOrder(
            orderId = orderId,
            updates = mapOf("deliveryIssue" to "", "updatedAt" to FieldValue.serverTimestamp()),
            onSuccess = onSuccess,
            onFailure = onFailure
        )
    }

    private suspend fun getProductSuspend(
        productId: String
    ) = suspendCancellableCoroutine<Products?> { cont ->
        productRepository.getProduct(
            productId = productId,
            onSuccess = { product ->
                cont.resume(product) {}
            },
            onFailure = {
                cont.resume(null) {}
            }
        )
    }

    suspend fun getOrderItemsWithProductInfo(
        items: List<Map<String, Any>>
    ): List<OrderItem> = coroutineScope {

        items.map { item ->
            async {
                val productId = item["productId"] as? String ?: ""
                val variantId = item["variantId"] as? String ?: ""
                val quantity = (item["quantity"] as? Number)?.toInt() ?: 0

                // What the order stored at purchase time is the truth (custom orders and items
                // whose product changed or was deleted rely on it); the product only fills gaps,
                // e.g. very old orders that stored ids only. A custom bag not based on a product
                // has productId "": nothing to look up.
                val storedName = (item["name"] as? String).orEmpty()
                val storedImage = (item["imageUrl"] as? String).orEmpty()
                val storedSize = (item["size"] as? String).orEmpty()
                val storedColor = (item["color"] as? String).orEmpty()
                val storedPrice = (item["price"] as? Number)?.toDouble() ?: 0.0

                val product = productId.takeIf { it.isNotBlank() }?.let { getProductSuspend(it) }
                val variant = product?.variants?.find { it.variantId == variantId }

                OrderItem(
                    productId = productId,
                    variantId = variantId,
                    quantity = quantity,
                    name = storedName.ifBlank {
                        product?.name?.ifBlank { null } ?: "Unknown product"
                    },
                    imageUrl = storedImage.ifBlank {
                        variant?.imageUrl?.ifBlank { null } ?: product?.imageUrl.orEmpty()
                    },
                    size = storedSize.ifBlank { variant?.size.orEmpty() },
                    color = storedColor.ifBlank { variant?.color.orEmpty() },
                    price = storedPrice.takeIf { it > 0.0 } ?: variant?.price ?: 0.0
                )
            }
        }.awaitAll()
    }

    fun calculatePricing(
        items: List<OrderItem>,
        discountPercentage: Double = 0.0
    ): OrderPricingDto {
        return pricingUseCase.calculatePricing(
            items,
            discountPercentage
        )
    }

}
