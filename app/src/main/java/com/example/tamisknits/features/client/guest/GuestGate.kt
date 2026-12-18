package com.example.tamisknits.features.client.guest

import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf

// Guests are simply signed out. Screens wrap account-only actions in requireAccount { ... }:
// signed-in users run the action, guests get the "Sign in to continue" sheet instead.
@Stable
class GuestGate(
    val isGuest: Boolean,
    private val onSignInRequired: () -> Unit,
    val onLogIn: () -> Unit,
    val onCreateAccount: () -> Unit,
) {
    fun requireAccount(action: () -> Unit) {
        if (isGuest) onSignInRequired() else action()
    }
}

// Defaults to a signed-in gate so screens shown outside ClientApp (previews) behave normally.
val LocalGuestGate = staticCompositionLocalOf {
    GuestGate(isGuest = false, onSignInRequired = {}, onLogIn = {}, onCreateAccount = {})
}
