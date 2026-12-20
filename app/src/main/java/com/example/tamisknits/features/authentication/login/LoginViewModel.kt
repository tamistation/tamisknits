package com.example.tamisknits.features.authentication.login


import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.tamisknits.features.authentication.components.AuthValidation
import com.example.tamisknits.models.UserStatuses
import com.example.tamisknits.navigation.AppRoute
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val forgotPasswordUseCase: ForgotPasswordUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // Kicked out because the admin blocked the account: open with the blocked message showing.
    private val _state = MutableStateFlow(
        LoginUiState(
            loginError = UserStatuses.BLOCKED_MESSAGE
                .takeIf { savedStateHandle.toRoute<AppRoute.Login>().accountBlocked }
        )
    )
    val state = _state.asStateFlow()

    private var resendTimer: Job? = null

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoggingIn = true)
            runCatching {
                loginUseCase.execute(LoginUseCase.Params(email, password))
            }.fold(
                onSuccess = { user ->
                    _state.value = _state.value.copy(
                        isLoggingIn = false,
                        loggedInUser = user,
                    )
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(
                        isLoggingIn = false,
                        loginError = if (error is AccountBlockedException) {
                            UserStatuses.BLOCKED_MESSAGE
                        } else {
                            error.message ?: "Login failed. Please try again."
                        },
                    )
                }
            )
        }
    }

    fun continueAsGuest() {
        loginUseCase.signOutForGuest()
    }

    fun consumeLoginState() {//this resets the state
        _state.value = _state.value.copy(
            loginError = null,
            loggedInUser = null,
        )
    }

    // ---- Forgot password sheet ----

    fun openForgotPassword(loginEmail: String) {
        _state.update { it.copy(forgotPassword = ForgotPasswordState(email = loginEmail.trim())) }
    }

    fun closeForgotPassword() {
        resendTimer?.cancel()
        _state.update { it.copy(forgotPassword = null) }
    }

    fun onForgotEmailChange(email: String) {
        updateForgot { it.copy(email = email, error = null) }
    }

    fun sendResetLink() {
        val sheet = _state.value.forgotPassword ?: return
        if (sheet.isSending) return
        // From the sent state, "Resend link" goes to the same address.
        val email = (sheet.sentTo ?: sheet.email).trim()
        AuthValidation.email(email)?.let { error ->
            updateForgot { it.copy(error = error) }
            return
        }

        updateForgot { it.copy(isSending = true, error = null) }
        viewModelScope.launch {
            runCatching { forgotPasswordUseCase.execute(email) }.fold(
                onSuccess = {
                    updateForgot { it.copy(isSending = false, sentTo = email) }
                    startResendCountdown()
                },
                onFailure = { error ->
                    updateForgot { it.copy(isSending = false, error = resetErrorMessage(error)) }
                }
            )
        }
    }

    private fun startResendCountdown() {
        resendTimer?.cancel()
        resendTimer = viewModelScope.launch {
            for (seconds in RESEND_SECONDS downTo 0) {
                updateForgot { it.copy(resendCountdown = seconds) }
                if (seconds > 0) delay(1_000)
            }
        }
    }

    private fun resetErrorMessage(error: Throwable): String = when (error) {
        is FirebaseNetworkException -> "No internet connection. Check your connection and try again."
        is FirebaseTooManyRequestsException -> "Too many attempts. Try again in a few minutes."
        // Firebase's own check for a malformed address.
        is FirebaseAuthInvalidCredentialsException -> "That email doesn't look right"
        else -> "Couldn't send the link. Please try again."
    }

    private fun updateForgot(change: (ForgotPasswordState) -> ForgotPasswordState) {
        _state.update { state ->
            state.forgotPassword?.let { state.copy(forgotPassword = change(it)) } ?: state
        }
    }

    override fun onCleared() {
        resendTimer?.cancel()
        super.onCleared()
    }

    private companion object {
        const val RESEND_SECONDS = 30
    }
}
