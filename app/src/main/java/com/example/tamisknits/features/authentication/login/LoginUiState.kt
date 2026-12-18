package com.example.tamisknits.features.authentication.login

import androidx.compose.runtime.Immutable
import com.example.tamisknits.models.User

@Immutable
data class LoginUiState(
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,
    val loggedInUser: User? = null,
    // null = the forgot password sheet is closed
    val forgotPassword: ForgotPasswordState? = null,
)

@Immutable
data class ForgotPasswordState(
    val email: String = "",
    val isSending: Boolean = false,
    // Set once a link was sent; the sheet then shows the "Check your email" state.
    val sentTo: String? = null,
    // Seconds until "Resend link" is enabled again.
    val resendCountdown: Int = 0,
    val error: String? = null,
) {
    val isSent: Boolean get() = sentTo != null
}
