package com.example.tamisknits.features.client.orders

import com.example.tamisknits.features.admin.ordersummary.OrderSummaryUseCase
import com.example.tamisknits.features.pricing.PricingUseCase
import com.example.tamisknits.models.ClientOrder
import com.example.tamisknits.models.ClientResult
import com.example.tamisknits.models.OrderItem
import com.example.tamisknits.models.OrderPricingDto
import com.example.tamisknits.models.OrderStatusConfig
import com.example.tamisknits.repository.ClientOrderRepository
import com.example.tamisknits.repository.OrderRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class OrdersUseCase @Inject constructor(
    private val orderRepository: ClientOrderRepository,
    private val repository: OrderRepository,
    private val orderSummaryUseCase: OrderSummaryUseCase,
    private val pricingUseCase: PricingUseCase
) {
    fun getOrders(clientId: String): Flow<ClientResult<List<ClientOrder>>> =
        orderRepository.getClientOrders(clientId)

    fun getOrder(orderId: String): Flow<ClientResult<ClientOrder?>> =
        orderRepository.getOrder(orderId)

    fun getOrderStatusConfig(): Flow<OrderStatusConfig> = repository.getOrderStatusConfig()

    // Orders placed from the client already carry name/price/image per item. Older or admin-created
    // orders only have ids, so those are filled in the same way the admin order summary does it.
    suspend fun resolveItems(order: ClientOrder): List<OrderItem> {
        val complete = order.items.isNotEmpty() &&
                order.items.all { it.name.isNotBlank() && it.price > 0.0 }
        return if (complete) order.items
        else orderSummaryUseCase.getOrderItemsWithProductInfo(order.order.items)
    }

    // Uses the percentage stored on the order so the total matches what the client was charged.
    fun calculatePricing(
        items: List<OrderItem>,
        discountPercentage: Double = 0.0
    ): OrderPricingDto =
        pricingUseCase.calculatePricing(items, discountPercentage)

    fun cancelOrder(
        orderId: String,
        reason: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) = orderRepository.cancelOrder(orderId, reason, onSuccess, onFailure)
}
