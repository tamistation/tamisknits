package com.example.tamisknits.repository

import com.example.tamisknits.models.ClientResult
import com.example.tamisknits.models.ClientTicket
import com.example.tamisknits.models.SupportTickets
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

// Creating tickets and sending/reading chat messages go through the shared SupportRepository;
// this only adds the client-scoped live reads that report errors and creation time.
class ClientSupportRepository(
    private val firestore: FirebaseFirestore
) {

    fun getTickets(clientId: String): Flow<ClientResult<List<ClientTicket>>> = callbackFlow {
        trySend(ClientResult.Loading)
        // Signed-out guests have no uid: answer empty instead of starting a listener the rules reject.
        if (clientId.isBlank()) {
            trySend(ClientResult.Success(emptyList()))
            close()
            return@callbackFlow
        }
        val listener = firestore.collection("SupportTickets")
            .whereEqualTo("clientId", clientId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    trySend(ClientResult.Error(error.message ?: "Couldn't load your tickets"))
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.map { it.toClientTicket() }
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()
                trySend(ClientResult.Success(list, snapshot?.metadata?.isFromCache == true))
            }
        awaitClose { listener.remove() }
    }

    fun getTicket(ticketId: String): Flow<ClientResult<SupportTickets?>> = callbackFlow {
        trySend(ClientResult.Loading)
        val listener = firestore.collection("SupportTickets").document(ticketId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { document, error ->
                if (error != null) {
                    trySend(ClientResult.Error(error.message ?: "Couldn't load this ticket"))
                    return@addSnapshotListener
                }
                val ticket = document?.takeIf { it.exists() }?.toSupportTicket()
                trySend(ClientResult.Success(ticket, document?.metadata?.isFromCache == true))
            }
        awaitClose { listener.remove() }
    }
}
