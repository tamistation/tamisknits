package com.example.tamisknits.features.admin.customrequests

import com.example.tamisknits.models.ClientCustomizationRequest
import com.example.tamisknits.models.CustomizationStatuses
import com.example.tamisknits.models.Orders
import com.example.tamisknits.models.User
import com.example.tamisknits.repository.OrderRepository
import com.example.tamisknits.repository.ProductRepository
import com.example.tamisknits.repository.SupportRepository
import com.example.tamisknits.repository.UserRepository
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

enum class QuoteField { PRICE, DAYS, NOTE }

class CustomRequestsAdminUseCase @Inject constructor(
    private val supportRepository: SupportRepository,
    private val userRepository: UserRepository,
    private val productRepository: ProductRepository,
    private val orderRepository: OrderRepository
) {
    fun getRequests(): Flow<Result<List<ClientCustomizationRequest>>> =
        supportRepository.getCustomizationRequests()

    fun getRequest(requestId: String): Flow<Result<ClientCustomizationRequest?>> =
        supportRepository.getCustomizationRequest(requestId)

    // The order created when the client accepted the quote (live: shows a cancellation).
    fun getLinkedOrder(orderId: String): Flow<Orders?> = orderRepository.listenToOrder(orderId)

    suspend fun getClient(uid: String): User? {
        if (uid.isBlank()) return null
        return suspendCancellableCoroutine { cont ->
            userRepository.getUser(
                uid,
                onSuccess = { if (cont.isActive) cont.resume(it) },
                onFailure = { if (cont.isActive) cont.resume(null) }
            )
        }
    }

    suspend fun getProductName(productId: String): String? {
        if (productId.isBlank()) return null
        return suspendCancellableCoroutine { cont ->
            productRepository.getProduct(
                productId,
                onSuccess = { if (cont.isActive) cont.resume(it.name) },
                onFailure = { if (cont.isActive) cont.resume(null) }
            )
        }
    }

    // Returns an error message per invalid field; empty map = valid.
    fun validateQuote(price: String, days: String, note: String): Map<QuoteField, String> =
        buildMap {
            val priceValue = price.trim().toDoubleOrNull()
            if (priceValue == null || priceValue <= 0.0 || priceValue > MAX_PRICE) {
                put(QuoteField.PRICE, "Enter a price between 0 and $MAX_PRICE")
            }
            val daysValue = days.trim().toIntOrNull()
            if (daysValue == null || daysValue !in 1..MAX_DAYS) {
                put(QuoteField.DAYS, "Enter between 1 and $MAX_DAYS days")
            }
            if (note.trim().length > MAX_NOTE) {
                put(QuoteField.NOTE, "Keep the note under $MAX_NOTE characters")
            }
        }

    fun validateRejectNote(note: String): String? = when {
        note.isBlank() -> "Tell the client why"
        note.trim().length > MAX_NOTE -> "Keep the note under $MAX_NOTE characters"
        else -> null
    }

    // Used both for the first quote and for editing it while the client hasn't answered.
    fun sendQuote(
        requestId: String,
        price: Double,
        days: Int,
        note: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) = supportRepository.updateCustomizationRequest(
        requestId,
        mapOf(
            "status" to CustomizationStatuses.QUOTED,
            "quotedPrice" to price,
            "estimatedDays" to days,
            "adminNote" to note.trim(),
            "quotedAt" to FieldValue.serverTimestamp()
        ),
        onSuccess,
        onFailure
    )

    fun reject(
        requestId: String,
        note: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) =
        supportRepository.updateCustomizationRequest(
            requestId,
            mapOf(
                "status" to CustomizationStatuses.REJECTED,
                "adminNote" to note.trim(),
                "rejectedAt" to FieldValue.serverTimestamp()
            ),
            onSuccess,
            onFailure
        )

    fun startMaking(requestId: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) =
        supportRepository.updateCustomizationRequest(
            requestId,
            mapOf(
                "status" to CustomizationStatuses.IN_PROGRESS,
                "startedAt" to FieldValue.serverTimestamp()
            ),
            onSuccess,
            onFailure
        )

    fun markCompleted(requestId: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) =
        supportRepository.updateCustomizationRequest(
            requestId,
            mapOf(
                "status" to CustomizationStatuses.COMPLETED,
                "completedAt" to FieldValue.serverTimestamp()
            ),
            onSuccess,
            onFailure
        )

    companion object {
        const val MAX_PRICE = 100_000
        const val MAX_DAYS = 365
        const val MAX_NOTE = 500
    }
}
