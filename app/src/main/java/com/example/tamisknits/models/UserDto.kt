package com.example.tamisknits.models

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val userType: UserType = UserType(),
    val status: String = UserStatuses.ACTIVE
)

// Admins can't be blocked: User Management hides the block action for them.
val User.isAdmin: Boolean
    get() = userType.type.equals("admin", ignoreCase = true)
