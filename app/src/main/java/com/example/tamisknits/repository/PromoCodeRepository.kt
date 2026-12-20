package com.example.tamisknits.repository

import com.example.tamisknits.models.PromoCode
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class PromoCodeRepository(
    private val firestore: FirebaseFirestore
) {

    private val promoCodes get() = firestore.collection(COLLECTION)

    // Admin only (rules block listing for everyone else). Newest first, sorted in memory.
    fun getPromoCodes(): Flow<Result<List<PromoCode>>> = callbackFlow {
        val listener = promoCodes.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Result.failure(error)); return@addSnapshotListener
            }
            val list = snapshot?.documents
                ?.map { it.toPromoCode() }
                ?.sortedByDescending { it.createdAt }
                ?: emptyList()
            trySend(Result.success(list))
        }
        awaitClose { listener.remove() }
    }

    // Single code lookup; any signed-in user may do this. null = no such code.
    fun getPromoCode(
        code: String,
        onSuccess: (PromoCode?) -> Unit,
        onFailure: (String) -> Unit
    ) {
        promoCodes.document(code).get()
            .addOnSuccessListener { doc -> onSuccess(doc.takeIf { it.exists() }?.toPromoCode()) }
            .addOnFailureListener { onFailure(it.message ?: "Couldn't check this code") }
    }

    // True when this customer already has a redemption doc for the code.
    fun hasRedeemed(
        code: String,
        uid: String,
        onSuccess: (Boolean) -> Unit,
        onFailure: (String) -> Unit
    ) {
        promoCodes.document(code).collection(REDEMPTIONS).document(uid).get()
            .addOnSuccessListener { onSuccess(it.exists()) }
            .addOnFailureListener { onFailure(it.message ?: "Couldn't check this code") }
    }

    // Done in a transaction so an existing code is never overwritten.
    fun createPromoCode(
        promo: PromoCode,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val ref = promoCodes.document(promo.code)
        firestore.runTransaction { transaction ->
            if (transaction.get(ref).exists()) {
                throw FirebaseFirestoreException(
                    CODE_EXISTS,
                    FirebaseFirestoreException.Code.ALREADY_EXISTS
                )
            }
            val data = promo.toEditableFields(forUpdate = false) + mapOf(
                "usedCount" to 0,
                "createdAt" to FieldValue.serverTimestamp()
            )
            transaction.set(ref, data)
            null
        }
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error ->
                val code = (error as? FirebaseFirestoreException)?.code
                onFailure(
                    if (code == FirebaseFirestoreException.Code.ALREADY_EXISTS) CODE_EXISTS
                    else error.message ?: "Couldn't create this code"
                )
            }
    }

    fun updatePromoCode(
        promo: PromoCode,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        promoCodes.document(promo.code)
            .update(promo.toEditableFields(forUpdate = true))
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it.message ?: "Couldn't save this code") }
    }

    // Removes the code and its redemption docs, so re-creating the same code later starts clean.
    fun deletePromoCode(
        code: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val ref = promoCodes.document(code)
        ref.collection(REDEMPTIONS).get()
            .addOnSuccessListener { snapshot ->
                val refs = snapshot.documents.map { it.reference } + ref
                // The parent is last, so it's only removed once every redemption chunk is gone.
                commitDeletes(refs.chunked(MAX_BATCH_WRITES), onSuccess, onFailure)
            }
            .addOnFailureListener { onFailure(it.message ?: "Couldn't delete this code") }
    }

    private fun commitDeletes(
        chunks: List<List<DocumentReference>>,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (chunks.isEmpty()) {
            onSuccess(); return
        }
        val batch = firestore.batch()
        chunks.first().forEach { batch.delete(it) }
        batch.commit()
            .addOnSuccessListener { commitDeletes(chunks.drop(1), onSuccess, onFailure) }
            .addOnFailureListener { onFailure(it.message ?: "Couldn't delete this code") }
    }

    companion object {
        const val COLLECTION = "PromoCodes"
        const val REDEMPTIONS = "redemptions"
        const val CODE_EXISTS = "A code with this name already exists"
        private const val MAX_BATCH_WRITES = 450
    }
}
