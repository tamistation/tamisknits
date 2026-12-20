package com.example.tamisknits.features.client.support

import com.example.tamisknits.models.ClientResult
import com.example.tamisknits.models.ClientTicket
import com.example.tamisknits.models.SupportTickets
import com.example.tamisknits.models.TicketMessage
import com.example.tamisknits.models.TicketStatuses
import com.example.tamisknits.repository.ClientSupportRepository
import com.example.tamisknits.repository.SupportRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SupportUseCase @Inject constructor(
    private val supportRepository: ClientSupportRepository,
    private val repository: SupportRepository
) {
    fun getTickets(clientId: String): Flow<ClientResult<List<ClientTicket>>> =
        supportRepository.getTickets(clientId)

    fun getTicket(ticketId: String): Flow<ClientResult<SupportTickets?>> =
        supportRepository.getTicket(ticketId)

    fun getTicketMessages(ticketId: String): Flow<List<TicketMessage>> =
        repository.getTicketMessages(ticketId)

    // Same document shape the admin support list reads. New tickets start as OPEN, which the admin
    // Pending tab and badge count together with legacy "pending" tickets (TicketStatuses.WAITING).
    fun createTicket(
        clientId: String,
        subject: String,
        message: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) = repository.addSupportTicket(
        SupportTickets(
            clientId = clientId,
            subject = subject,
            message = message,
            status = TicketStatuses.OPEN
        ),
        onSuccess,
        onFailure
    )

    fun sendMessage(
        ticketId: String,
        clientId: String,
        text: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) = repository.addTicketMessage(
        TicketMessage(
            ticketId = ticketId,
            senderId = clientId,
            senderType = SENDER_CLIENT,
            message = text
        ),
        onSuccess,
        onFailure
    )

    companion object {
        const val SENDER_CLIENT = "client"
        const val SENDER_ADMIN = "admin"
    }
}
