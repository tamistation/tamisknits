package com.example.tamisknits.dialogs


import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tamisknits.theme.AppColors

// Destructive: for cancel / delete / log out. "Go back" is the solid, safe choice; confirm is pale.
// Positive: for accept / confirm / complete. Confirm is the solid primary button; dismiss is a text button.
enum class ConfirmationStyle { Destructive, Positive }

//this is a reusable popup dialogue
//instead of writing one everytime
// we can customize with different text,color...
@Composable
fun ConfirmationDialog(// those are the parameter for this function
    title: String,
    message: String,
    confirmLabel: String,
    style: ConfirmationStyle = ConfirmationStyle.Destructive,
    dismissLabel: String = "Go back",
    inputValue: String? = null,
    inputPlaceholder: String = "",
    onInputChange: ((String) -> Unit)? = null,
    confirmEnabled: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(title, fontWeight = FontWeight.Bold, color = AppColors.TextDark)
        },
        text = {
            Column {
                Text(message, fontSize = 14.sp, color = AppColors.TextMuted)

                if (inputValue != null && onInputChange != null) {

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = inputValue,//new value set ,read
                        onValueChange = onInputChange,//catches the new text writes it
                        placeholder = { Text(inputPlaceholder, fontSize = 13.sp) },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppColors.Terracotta,
                            unfocusedBorderColor = AppColors.Outline
                        )
                    )
                }

            }
        },

        confirmButton = {
            when (style) {
                ConfirmationStyle.Destructive -> Button(
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.CancelButtonBackground,
                        disabledContainerColor = AppColors.CancelButtonBackground.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(confirmLabel, color = AppColors.Terracotta)
                }

                ConfirmationStyle.Positive -> Button(
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Terracotta,
                        contentColor = AppColors.OnTerracotta,
                        disabledContainerColor = AppColors.Terracotta.copy(alpha = 0.4f),
                        disabledContentColor = AppColors.OnTerracotta
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(confirmLabel, color = AppColors.OnTerracotta)
                }
            }
        },

        dismissButton = {
            when (style) {
                ConfirmationStyle.Destructive -> Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(dismissLabel, color = AppColors.Surface)
                }

                ConfirmationStyle.Positive -> TextButton(onClick = onDismiss) {
                    Text(dismissLabel, color = AppColors.TextSecondary)
                }
            }
        }
    )
}
