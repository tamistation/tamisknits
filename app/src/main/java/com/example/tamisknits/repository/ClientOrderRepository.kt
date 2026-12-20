package com.example.tamisknits.repository

import com.example.tamisknits.models.ClientOrder
import com.example.tamisknits.models.ClientResult
import com.example.tamisknits.models.CustomizationStatuses
import com.example.tamisknits.models.OrderItem
import com.example.tamisknits.models.OrderStatuses
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class ClientOrderRepository(
    private val firestore: FirebaseFirestore
) {

    // Sorted in memory so this query doesn't need a composite index.
    fun getClientOrders(clientId: String): Flow<ClientResult<List<ClientOrder>>> = callbackFlow {
        trySend(ClientResult.Loading)
        // Signed-out guests have no uid: answer empty instead of starting a listener the rules reject.
        if (clientId.isBlank()) {
            trySend(ClientResult.Success(emptyList()))
            close()
            return@callbackFlow
        }
        val listener = firestore.collection("Orders")
            .whereEqualTo("clientId", clientId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    trySend(ClientResult.Error(error.message ?: "Couldn't load your orders"))
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.map { it.toClientOrder() }
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()
                trySend(ClientResult.Success(list, snapshot?.metadata?.isFromCache == true))
            }
        awaitClose { listener.remove() }
    }

    fun getOrder(orderId: String): Flow<ClientResult<ClientOrder?>> = callbackFlow {
        trySend(ClientResult.Loading)
        val listener = firestore.collection("Orders").document(orderId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { document, error ->
                if (error != null) {
                    trySend(ClientResult.Error(error.message ?: "Couldn't load this order"))
                    return@addSnapshotListener
                }
                val order = document?.takeIf { it.exists() }?.toClientOrder()
                trySend(ClientResult.Success(order, document?.metadata?.isFromCache == true))
            }
        awaitClose { listener.remove() }
    }

    // The order is written, the purchased cart lines are cleared and the promo code's usage is
    // recorded in one batch, so a failure never leaves a half-placed order behind.
    // promoCode is "" when no code is used; recordRedemption is set for one-per-customer codes.
    fun placeOrder(
        clientId: String,
        items: List<OrderItem>,
        totalPrice: Double,
        shippingAddress: Map<String, String>,
        paymentMethod: String,
        orderNotes: String,
        cartIds: List<String>,
        promoCode: String,
        discountPercentage: Double,
        recordRedemption: Boolean,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val orderRef = firestore.collection("Orders").document()
        val data = orderData(
            clientId = clientId,
            items = items,
            totalPrice = totalPrice,
            shippingAddress = shippingAddress,
            paymentMethod = paymentMethod,
            orderNotes = orderNotes,
            promoCode = promoCode,
            discountPercentage = if (promoCode.isBlank()) 0.0 else discountPercentage
        )

        val batch = firestore.batch()
        batch.set(orderRef, data)
        cartIds.forEach { cartId ->
            batch.delete(firestore.collection("Cart").document(cartId))
        }
        if (promoCode.isNotBlank()) {
            val promoRef = firestore.collection(PromoCodeRepository.COLLECTION).document(promoCode)
            batch.update(promoRef, "usedCount", FieldValue.increment(1))
            if (recordRedemption) {
                batch.set(
                    promoRef.collection(PromoCodeRepository.REDEMPTIONS).document(clientId),
                    mapOf(
                        "orderId" to orderRef.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
        batch.commit()
            .addOnSuccessListener { onSuccess(orderRef.id) }
            .addOnFailureListener { onFailure(it.message ?: "Failed to place order") }
    }

    // Accepting a custom request quote: the order and the request's link to it are written in one
    // batch (firestore.rules checks both sides). wasQuoted = the request is still 'quoted' (it
    // becomes accepted now); false = it was accepted earlier without an order (only the link).
    fun placeCustomOrder(
        clientId: String,
        requestId: String,
        wasQuoted: Boolean,
        item: OrderItem,
        totalPrice: Double,
        shippingAddress: Map<String, String>,
        paymentMethod: String,
        orderNotes: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val orderRef = firestore.collection("Orders").document()
        val data = orderData(
            clientId = clientId,
            items = listOf(item),
            totalPrice = totalPrice,
            shippingAddress = shippingAddress,
            paymentMethod = paymentMethod,
            orderNotes = orderNotes,
            promoCode = "",
            discountPercentage = 0.0,
            customRequestId = requestId
        )
        val requestUpdate = buildMap<String, Any> {
            if (wasQuoted) {
                put("status", CustomizationStatuses.ACCEPTED)
                put("respondedAt", FieldValue.serverTimestamp())
            }
            put("orderId", orderRef.id)
            put("updatedAt", FieldValue.serverTimestamp())
        }

        val batch = firestore.batch()
        batch.set(orderRef, data)
        batch.update(
            firestore.collection("CustomizationRequests").document(requestId),
            requestUpdate
        )
        batch.commit()
            .addOnSuccessListener { onSuccess(orderRef.id) }
            .addOnFailureListener { onFailure(it.message ?: "Failed to place order") }
    }

    // Every client-created order has exactly these fields (checkout and custom orders alike), so
    // admin, driver, dashboard and tracking read them the same way. customRequestId "" = normal.
    private fun orderData(
        clientId: String,
        items: List<OrderItem>,
        totalPrice: Double,
        shippingAddress: Map<String, String>,
        paymentMethod: String,
        orderNotes: String,
        promoCode: String,
        discountPercentage: Double,
        customRequestId: String = ""
    ): HashMap<String, Any> = hashMapOf(
        "clientId" to clientId,
        "deliveryId" to "",
        "items" to items.map { it.toFirestoreMap() },
        "totalPrice" to totalPrice,
        "status" to OrderStatuses.PENDING,
        "shippingAddress" to shippingAddress,
        "isCustomOrder" to customRequestId.isNotBlank(),
        "paymentMethod" to paymentMethod,
        "orderNotes" to orderNotes,
        "promoCode" to promoCode,
        "discountPercentage" to discountPercentage,
        "stockDeducted" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).apply {
        if (customRequestId.isNotBlank()) put("customRequestId", customRequestId)
    }

    fun cancelOrder(
        orderId: String,
        reason: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        firestore.collection("Orders").document(orderId)
            .update(
                mapOf(
                    "status" to OrderStatuses.CANCELLED,
                    "cancellationReason" to reason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it.message ?: "Failed to cancel order") }
    }
}
