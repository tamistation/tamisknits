package com.example.tamisknits.models

// Values of User/{uid}.status. The admin toggles them in User Management.
object UserStatuses {
    const val ACTIVE = "active"
    const val BLOCKED = "blocked"

    const val BLOCKED_MESSAGE = "This account has been blocked. Contact Tamis Knits for help."

    fun isBlocked(status: String?): Boolean = status.equals(BLOCKED, ignoreCase = true)
}
