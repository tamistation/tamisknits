package com.example.tamisknits.features.authentication.components

import android.util.Patterns

internal const val MIN_PASSWORD_LENGTH = 6

internal enum class PasswordStrength(val segments: Int, val label: String) {
    WEAK(1, "Weak password"),
    OKAY(2, "Okay password"),
    GOOD(3, "Good password")
}

internal object AuthValidation {
    fun email(value: String): String? = when {
        value.isBlank() -> "Enter your email"
        !Patterns.EMAIL_ADDRESS.matcher(value.trim()).matches() -> "That email doesn't look right"
        else -> null
    }

    fun requiredPassword(value: String): String? =
        if (value.isBlank()) "Enter your password" else null

    fun newPassword(value: String): String? = when {
        value.isBlank() -> "Enter a password"
        value.length < MIN_PASSWORD_LENGTH -> "Use at least $MIN_PASSWORD_LENGTH characters"
        else -> null
    }

    fun confirmPassword(password: String, confirm: String): String? = when {
        confirm.isBlank() -> "Confirm your password"
        confirm != password -> "Passwords don't match. Type the same password twice."
        else -> null
    }

    // A hint shown while typing; newPassword() above stays the rule that blocks sign-up.
    // One point each for: 8+ characters, a letter, a digit or symbol.
    fun passwordStrength(value: String): PasswordStrength {
        val score = listOf(
            value.length >= 8,
            value.any { it.isLetter() },
            value.any { it.isDigit() || !it.isLetterOrDigit() }
        ).count { it }
        return when {
            score >= 3 -> PasswordStrength.GOOD
            score == 2 -> PasswordStrength.OKAY
            else -> PasswordStrength.WEAK
        }
    }

    fun name(value: String): String? = if (value.isBlank()) "Enter your name" else null

    fun phone(value: String): String? = when {
        value.isBlank() -> "Enter your phone number"
        value.count { it.isDigit() } < 7 -> "Enter a valid phone number"
        else -> null
    }
}
