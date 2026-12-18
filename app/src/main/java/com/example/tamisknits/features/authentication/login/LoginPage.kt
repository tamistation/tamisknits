package com.example.tamisknits.features.authentication.login

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.tamisknits.features.authentication.components.AuthErrorDialog
import com.example.tamisknits.features.authentication.components.AuthFooterLink
import com.example.tamisknits.features.authentication.components.AuthPasswordField
import com.example.tamisknits.features.authentication.components.AuthScaffold
import com.example.tamisknits.features.authentication.components.AuthTextField
import com.example.tamisknits.features.authentication.components.AuthValidation
import com.example.tamisknits.features.authentication.components.ForgotPasswordSheet
import com.example.tamisknits.models.User
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppTextStyles
import com.example.tamisknits.ui.components.PrimaryButton
import com.example.tamisknits.ui.components.SecondaryButton

@Composable
fun LoginPage(
    viewModel: LoginViewModel,
    onLoginSuccess: (User) -> Unit,
    onRedirectToRegister: () -> Unit,
    // Guest mode isn't built yet: the "or" divider and the guest button only show when this is set.
    onBrowseAsGuest: (() -> Unit)? = null,
) {
    val loginState by viewModel.state.collectAsState()

    LoginContent(
        isLoggingIn = loginState.isLoggingIn,
        loginError = loginState.loginError,
        onLogin = viewModel::login,
        onRegister = onRedirectToRegister,
        onForgotPassword = viewModel::openForgotPassword,
        onBrowseAsGuest = onBrowseAsGuest?.let { openGuestApp ->
            {
                viewModel.continueAsGuest()
                openGuestApp()
            }
        },
        onDismissError = viewModel::consumeLoginState,
    )

    loginState.forgotPassword?.let { sheet ->
        ForgotPasswordSheet(
            state = sheet,
            onEmailChange = viewModel::onForgotEmailChange,
            onSend = viewModel::sendResetLink,
            onClose = viewModel::closeForgotPassword
        )
    }

    LaunchedEffect(loginState.loggedInUser) {
        loginState.loggedInUser?.let { user ->
            onLoginSuccess(user)
            viewModel.consumeLoginState()
        }
    }
}

@Composable
private fun LoginContent(
    isLoggingIn: Boolean,
    loginError: String?,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: () -> Unit,
    onForgotPassword: (email: String) -> Unit,
    onBrowseAsGuest: (() -> Unit)?,
    onDismissError: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    fun submit() {
        emailError = AuthValidation.email(email)
        passwordError = AuthValidation.requiredPassword(password)
        if (emailError == null && passwordError == null) {
            focusManager.clearFocus()
            onLogin(email.trim(), password)
        }
    }

    AuthScaffold(
        title = "Welcome back",
        subtitle = "Your favourite handmade pieces are waiting for you.",
        heroHeight = 320.dp,
        logoWidth = 210.dp,
        footer = {
            AuthFooterLink(prompt = "New here?", action = "Create an account", onClick = onRegister)
        }
    ) {
        AuthTextField(
            value = email,
            onValueChange = { email = it; emailError = null },
            label = "Email",
            icon = Icons.Outlined.Email,
            error = emailError,
            keyboardType = KeyboardType.Email
        )
        Spacer(Modifier.height(16.dp))
        AuthPasswordField(
            value = password,
            onValueChange = { password = it; passwordError = null },
            label = "Password",
            error = passwordError,
            imeAction = ImeAction.Done,
            onImeAction = { submit() }
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = {
                focusManager.clearFocus()
                onForgotPassword(email)
            }) {
                Text(
                    "Forgot password?",
                    style = AppTextStyles.Label.copy(color = AppColors.Terracotta)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        PrimaryButton(
            text = "Log in",
            onClick = { submit() },
            loading = isLoggingIn,
            modifier = Modifier.fillMaxWidth()
        )

        if (onBrowseAsGuest != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(Modifier.weight(1f), color = AppColors.Outline)
                Text("or", style = AppTextStyles.Caption.copy(color = AppColors.TextSecondary))
                HorizontalDivider(Modifier.weight(1f), color = AppColors.Outline)
            }
            SecondaryButton(
                text = "Browse as a guest",
                onClick = onBrowseAsGuest,
                border = BorderStroke(1.5.dp, AppColors.Terracotta),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    loginError?.let { AuthErrorDialog(message = it, onDismiss = onDismissError) }
}
