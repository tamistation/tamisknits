package com.example.tamisknits.features.authentication.login

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class ForgotPasswordUseCase @Inject constructor(
    private val auth: FirebaseAuth,
) {
    // Throws on network / rate-limit / malformed-email errors. An unknown account counts as success,
    // so the screen never reveals whether an email is registered.
    suspend fun execute(email: String) {
        try {
            auth.sendPasswordResetEmail(email).await()
        } catch (e: FirebaseAuthInvalidUserException) {
            // No account for this email (or it's disabled): behave exactly like a successful send.
        }
    }
}
