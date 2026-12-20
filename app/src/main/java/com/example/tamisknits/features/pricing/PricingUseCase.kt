package com.example.tamisknits.features.pricing

import com.example.tamisknits.models.OrderItem
import com.example.tamisknits.models.OrderPricingDto
import javax.inject.Inject

class PricingUseCase @Inject constructor() {

    companion object {
        // Flat delivery fee added to every order. firestore.rules checks custom orders
        // (totalPrice == quotedPrice + 5.0) against this value: change both together.
        const val DELIVERY_FEE = 5.0
    }

    fun calculatePricing(
        items: List<OrderItem>,
        discountPercentage: Double = 0.0
    ): OrderPricingDto {

        val subtotal = items.sumOf { item ->
            item.price * item.quantity
        }

        val discountAmount =
            subtotal * (discountPercentage / 100.0)

        val total =
            subtotal + DELIVERY_FEE - discountAmount

        return OrderPricingDto(
            subtotal = subtotal,
            deliveryFee = DELIVERY_FEE,
            discountPercentage = discountPercentage,
            discountAmount = discountAmount,
            total = total
        )
    }
}
