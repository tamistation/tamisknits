package com.example.tamisknits.features.client.guest

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppShapes
import com.example.tamisknits.theme.AppTextStyles
import com.example.tamisknits.ui.components.PrimaryButton
import com.example.tamisknits.ui.components.SecondaryButton

internal const val GuestPromptTitle = "Sign in to continue"
internal const val GuestPromptMessage =
    "Create an account or log in to save favourites, order and track your pieces."

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignInPromptSheet(
    onLogIn: () -> Unit,
    onCreateAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
        shape = AppShapes.Sheet,
        dragHandle = { BottomSheetDefaults.DragHandle(color = AppColors.Outline) }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GuestPromptContent(onLogIn = onLogIn, onCreateAccount = onCreateAccount)
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onDismiss) {
                Text("Not now", style = AppTextStyles.Label.copy(color = AppColors.TextSecondary))
            }
        }
    }
}

// Shared by the sheet and the guest Profile tab. Same button styles as the auth screens.
@Composable
internal fun ColumnScope.GuestPromptContent(onLogIn: () -> Unit, onCreateAccount: () -> Unit) {
    Column(
        Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(GuestPromptTitle, style = AppTextStyles.Title, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(GuestPromptMessage, style = AppTextStyles.BodySmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        PrimaryButton(text = "Log in", onClick = onLogIn, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        SecondaryButton(
            text = "Create an account",
            onClick = onCreateAccount,
            border = BorderStroke(1.5.dp, AppColors.Terracotta),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
