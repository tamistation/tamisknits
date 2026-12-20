package com.example.tamisknits.models


data class ClientTicket(
    val ticket: SupportTickets = SupportTickets(),
    val createdAt: Long = 0L
) {
    val ticketId: String get() = ticket.ticketId
    val isClosed: Boolean get() = ticket.status == TicketStatuses.DONE
}

object TicketStatuses {
    // New tickets are created as OPEN by the client app.
    const val OPEN = "open"

    // Legacy: older tickets were created as "pending". Treated exactly like OPEN everywhere.
    const val PENDING = "pending"
    const val ACTIVE = "active"
    const val DONE = "done"

    // Waiting for the admin: the admin Pending tab, its badge and the dashboard count these.
    val WAITING: Set<String> = setOf(OPEN, PENDING)

    // Not resolved yet (what the dashboard calls "open support tickets").
    val UNRESOLVED: Set<String> = WAITING + ACTIVE

    fun isWaiting(status: String): Boolean = status in WAITING

    // Admin workflow: waiting -> active -> done, and back. null = no step in that direction.
    fun next(status: String): String? = when {
        isWaiting(status) -> ACTIVE
        status == ACTIVE -> DONE
        else -> null
    }

    fun previous(status: String): String? = when (status) {
        DONE -> ACTIVE
        ACTIVE -> OPEN
        else -> null
    }

    fun label(status: String): String = when (status) {
        OPEN, PENDING -> "Waiting for reply"
        ACTIVE -> "In progress"
        DONE -> "Resolved"
        else -> status.replaceFirstChar { it.uppercase() }
    }
}
