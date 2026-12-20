package com.example.tamisknits.repository

import com.example.tamisknits.models.ClientCustomizationRequest
import com.example.tamisknits.models.ClientResult
import com.example.tamisknits.models.CustomizationRequest
import com.example.tamisknits.models.CustomizationStatuses
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class ClientCustomizationRepository(
    private val firestore: FirebaseFirestore
) {

    fun getRequests(clientId: String): Flow<ClientResult<List<ClientCustomizationRequest>>> =
        callbackFlow {
            trySend(ClientResult.Loading)
            // Signed-out guests have no uid: answer empty instead of starting a listener the rules reject.
            if (clientId.isBlank()) {
                trySend(ClientResult.Success(emptyList()))
                close()
                return@callbackFlow
            }
            val listener = firestore.collection("CustomizationRequests")
                .whereEqualTo("clientId", clientId)
                .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    if (error != null) {
                        trySend(ClientResult.Error(error.message ?: "Couldn't load your requests"))
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents
                        ?.map { it.toClientCustomizationRequest() }
                        ?.sortedByDescending { it.createdAt }
                        ?: emptyList()
                    trySend(ClientResult.Success(list, snapshot?.metadata?.isFromCache == true))
                }
            awaitClose { listener.remove() }
        }

    fun getRequest(requestId: String): Flow<ClientResult<ClientCustomizationRequest?>> =
        callbackFlow {
            trySend(ClientResult.Loading)
            val listener = firestore.collection("CustomizationRequests").document(requestId)
                .addSnapshotListener(MetadataChanges.INCLUDE) { doc, error ->
                    if (error != null) {
                        trySend(ClientResult.Error(error.message ?: "Couldn't load this request"))
                        return@addSnapshotListener
                    }
                    trySend(
                        ClientResult.Success(
                            doc?.takeIf { it.exists() }?.toClientCustomizationRequest(),
                            doc?.metadata?.isFromCache == true
                        )
                    )
                }
            awaitClose { listener.remove() }
        }

    // Declining a quote. Accepting goes through ClientOrderRepository.placeCustomOrder, because
    // the rules only allow 'accepted' together with the new order's orderId.
    fun respondToQuote(
        requestId: String,
        accept: Boolean,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val status = if (accept) CustomizationStatuses.ACCEPTED else CustomizationStatuses.DECLINED
        firestore.collection("CustomizationRequests").document(requestId)
            .update(
                mapOf(
                    "status" to status,
                    "respondedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it.message ?: "Couldn't send your answer") }
    }

    // Same document shape as SupportRepository.addCustomizationRequest, plus referenceImageUrl.
    fun submitRequest(
        request: CustomizationRequest,
        referenceImageUrl: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val data = hashMapOf(
            "clientId" to request.clientId,
            "adminId" to request.adminId,
            "productId" to request.productId,
            "details" to request.details,
            "colorPreference" to request.colorPreference,
            "sizePreference" to request.sizePreference,
            "status" to request.status,
            "referenceImageUrl" to referenceImageUrl,
            "createdAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("CustomizationRequests").add(data)
            .addOnSuccessListener { doc -> onSuccess(doc.id) }
            .addOnFailureListener { onFailure(it.message ?: "Failed to send request") }
    }
}
