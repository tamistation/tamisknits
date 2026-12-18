package com.example.tamisknits.features.authentication.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.tamisknits.features.authentication.login.ForgotPasswordState
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppShapes
import com.example.tamisknits.theme.AppTextStyles
import com.example.tamisknits.ui.components.PrimaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ForgotPasswordSheet(
    state: ForgotPasswordState,
    onEmailChange: (String) -> Unit,
    onSend: () -> Unit,
    onClose: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
        shape = AppShapes.Sheet,
        dragHandle = { BottomSheetDefaults.DragHandle(color = AppColors.Outline) }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 460.dp)) {
                if (state.isSent) SentContent(state, onSend, onClose)
                else FormContent(state, onEmailChange, onSend, onClose)
            }
        }
    }
}

@Composable
private fun ColumnScope.FormContent(
    state: ForgotPasswordState,
    onEmailChange: (String) -> Unit,
    onSend: () -> Unit,
    onClose: () -> Unit,
) {
    Text("Reset your password", style = AppTextStyles.Title)
    Spacer(Modifier.height(6.dp))
    Text(
        "Enter the email you signed up with and we'll send you a link to choose a new password.",
        style = AppTextStyles.BodySmall
    )
    Spacer(Modifier.height(24.dp))
    AuthTextField(
        value = state.email,
        onValueChange = onEmailChange,
        label = "Email",
        icon = Icons.Outlined.Email,
        error = state.error,
        keyboardType = KeyboardType.Email,
        imeAction = ImeAction.Send,
        onImeAction = onSend
    )
    Spacer(Modifier.height(24.dp))
    PrimaryButton(
        text = "Send reset link",
        onClick = onSend,
        loading = state.isSending,
        enabled = !state.isSending,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))
    TextButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterHorizontally)) {
        Text("Back to log in", style = AppTextStyles.Label.copy(color = AppColors.Terracotta))
    }
}

@Composable
private fun SentContent(
    state: ForgotPasswordState,
    onResend: () -> Unit,
    onClose: () -> Unit,
) {
    val canResend = state.resendCountdown == 0 && !state.isSending
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(64.dp)
                .background(AppColors.DeliveredSoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.MarkEmailRead,
                contentDescription = null,
                tint = AppColors.DeliveredDeep,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text("Check your email", style = AppTextStyles.Title, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            "If an account exists for ${state.sentTo}, we've sent a link to reset your password. " +
                    "It can take a minute to arrive.",
            style = AppTextStyles.BodySmall,
            textAlign = TextAlign.Center
        )
        state.error?.let {
            Spacer(Modifier.height(10.dp))
            Text(
                it,
                style = AppTextStyles.Caption.copy(color = AppColors.Cancelled),
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(24.dp))
        PrimaryButton(
            text = "Back to log in",
            onClick = onClose,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onResend, enabled = canResend) {
            Text(
                when {
                    state.isSending -> "Sending…"
                    state.resendCountdown > 0 -> "Resend link in ${state.resendCountdown} s"
                    else -> "Resend link"
                },
                style = AppTextStyles.Label.copy(
                    color = if (canResend) AppColors.Terracotta else AppColors.TextMuted
                )
            )
        }
    }
}
