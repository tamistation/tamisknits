package com.example.tamisknits.models

// Every status a CustomizationRequests document can have.
// pending -> quoted -> accepted / declined (client decides); rejected, in_progress, completed are admin-only.
object CustomizationStatuses {
    const val PENDING = "pending"
    const val QUOTED = "quoted"
    const val ACCEPTED = "accepted"
    const val DECLINED = "declined"
    const val REJECTED = "rejected"
    const val IN_PROGRESS = "in_progress"
    const val COMPLETED = "completed"

    // Admin list tabs
    val NEW = listOf(PENDING)
    val QUOTED_GROUP = listOf(QUOTED)
    val ACTIVE = listOf(ACCEPTED, IN_PROGRESS)
    val CLOSED = listOf(DECLINED, REJECTED, COMPLETED)

    fun label(status: String): String = when (status) {
        PENDING -> "Pending review"
        QUOTED -> "Quote sent"
        ACCEPTED -> "Accepted"
        DECLINED -> "Declined"
        REJECTED -> "Rejected"
        IN_PROGRESS -> "In progress"
        COMPLETED -> "Completed"
        else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    // One-line explanation for the client, by status.
    fun clientDescription(status: String): String = when (status) {
        PENDING -> "We received your request and will send you a quote soon."
        QUOTED -> "The shop sent you a quote. Accept it to start production, or decline it."
        ACCEPTED -> "You accepted the quote. We'll start making your bag shortly."
        DECLINED -> "You declined the quote."
        REJECTED -> "Sorry, the shop can't make this request."
        IN_PROGRESS -> "Your bag is being made."
        COMPLETED -> "Your custom bag is ready!"
        else -> ""
    }

    private val happyPath = listOf(PENDING, QUOTED, ACCEPTED, IN_PROGRESS, COMPLETED)

    // Status history for the details screens. A rejected / declined request ends at that step.
    fun timeline(request: CustomizationRequest, createdAt: Long): List<RequestTimelineEntry> {
        val status = request.status
        val entries = mutableListOf(RequestTimelineEntry("Submitted", createdAt, true))
        if (status == REJECTED) {
            entries += RequestTimelineEntry("Rejected by shop", request.rejectedAt, true)
            return entries
        }
        val reached = if (status == DECLINED) happyPath.indexOf(QUOTED)
        else happyPath.indexOf(status).coerceAtLeast(0)

        entries += RequestTimelineEntry("Quote sent", request.quotedAt, reached >= 1)
        if (status == DECLINED) {
            entries += RequestTimelineEntry("Declined by client", request.respondedAt, true)
            return entries
        }
        entries += RequestTimelineEntry("Accepted by client", request.respondedAt, reached >= 2)
        entries += RequestTimelineEntry("In progress", request.startedAt, reached >= 3)
        entries += RequestTimelineEntry("Completed", request.completedAt, reached >= 4)
        return entries
    }
}

data class RequestTimelineEntry(
    val label: String,
    val at: Long,
    val done: Boolean
)
