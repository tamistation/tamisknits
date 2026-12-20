package com.example.tamisknits.repository

import com.example.tamisknits.models.ClientProduct
import com.example.tamisknits.models.ClientResult
import com.example.tamisknits.models.HomeCarousel
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class ClientProductRepository(
    private val firestore: FirebaseFirestore
) {

    // MetadataChanges.INCLUDE re-emits when the data switches between cache and server,
    // which is what drives the offline banner.
    fun getProducts(): Flow<ClientResult<List<ClientProduct>>> = callbackFlow {
        trySend(ClientResult.Loading)
        val listener = firestore.collection("Products")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    trySend(ClientResult.Error(error.message ?: "Couldn't load products"))
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.map { it.toClientProduct() } ?: emptyList()
                trySend(ClientResult.Success(list, snapshot?.metadata?.isFromCache == true))
            }
        awaitClose { listener.remove() }
    }

    // Ordered ids the admin picked for the home carousel. Any error (missing doc, rules) just
    // emits an empty list so the home screen falls back to its automatic picks.
    fun getHomeCarouselIds(): Flow<List<String>> = callbackFlow {
        val listener = firestore.collection(HomeCarousel.COLLECTION)
            .document(HomeCarousel.DOCUMENT)
            .addSnapshotListener { document, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val ids = (document?.get(HomeCarousel.FIELD_PRODUCT_IDS) as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                trySend(ids)
            }
        awaitClose { listener.remove() }
    }

    fun getProduct(productId: String): Flow<ClientResult<ClientProduct?>> = callbackFlow {
        trySend(ClientResult.Loading)
        // document("") throws (not a valid path): a blank id is simply "no such product".
        if (productId.isBlank()) {
            trySend(ClientResult.Success(null))
            close()
            return@callbackFlow
        }
        val listener = firestore.collection("Products").document(productId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { document, error ->
                if (error != null) {
                    trySend(ClientResult.Error(error.message ?: "Couldn't load this product"))
                    return@addSnapshotListener
                }
                val product = document?.takeIf { it.exists() }?.toClientProduct()
                trySend(ClientResult.Success(product, document?.metadata?.isFromCache == true))
            }
        awaitClose { listener.remove() }
    }

    // One-off read straight from the server (never the cache), keyed by productId. Products that
    // no longer exist are simply missing from the map. whereIn takes at most 30 ids per query.
    fun getProductsOnce(
        productIds: List<String>,
        onSuccess: (Map<String, ClientProduct>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val ids = productIds.filter { it.isNotBlank() }.distinct()
        if (ids.isEmpty()) {
            onSuccess(emptyMap()); return
        }
        val queries = ids.chunked(30).map { chunk ->
            firestore.collection("Products")
                .whereIn(FieldPath.documentId(), chunk)
                .get(Source.SERVER)
        }
        Tasks.whenAllSuccess<QuerySnapshot>(queries)
            .addOnSuccessListener { snapshots ->
                onSuccess(
                    snapshots.flatMap { it.documents }
                        .map { it.toClientProduct() }
                        .associateBy { it.productId }
                )
            }
            .addOnFailureListener { onFailure(it.message ?: "Couldn't check stock") }
    }
}
