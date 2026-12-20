package com.example.tamisknits.features.admin.promocodes.edit

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.tamisknits.dialogs.ConfirmationDialog
import com.example.tamisknits.dialogs.ConfirmationStyle
import com.example.tamisknits.features.admin.promocodes.PromoField
import com.example.tamisknits.features.client.common.ClientFormat
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppDimens
import com.example.tamisknits.theme.AppShapes
import com.example.tamisknits.theme.AppTextStyles
import com.example.tamisknits.ui.components.AppCard
import com.example.tamisknits.ui.components.AppSnackbarHost
import com.example.tamisknits.ui.components.AppTextField
import com.example.tamisknits.ui.components.ErrorView
import com.example.tamisknits.ui.components.LoadingView
import com.example.tamisknits.ui.components.MessageEffect
import com.example.tamisknits.ui.components.PrimaryButton
import com.example.tamisknits.ui.components.ScreenTopBar
import com.example.tamisknits.ui.components.SecondaryButton
import com.example.tamisknits.ui.components.readableWidth

@Composable
fun PromoCodeEditPage(
    viewModel: PromoCodeEditViewModel,
    onBackClick: () -> Unit,
    onDone: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    MessageEffect(uiState.message, snackbarHostState, onShown = viewModel::consumeMessage)

    LaunchedEffect(uiState.isDone) {
        if (uiState.isDone) onDone()
    }

    Scaffold(
        containerColor = AppColors.Cream,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { AppSnackbarHost(snackbarHostState) },
        topBar = {
            ScreenTopBar(
                title = if (uiState.isEditing) "Edit discount code" else "New discount code",
                subtitle = if (uiState.isEditing) uiState.form.code else null,
                onBack = onBackClick
            )
        },
        bottomBar = {
            if (!uiState.isLoading && uiState.errorMessage == null) {
                Surface(color = AppColors.Surface, shadowElevation = 12.dp) {
                    PrimaryButton(
                        text = if (uiState.isEditing) "Save changes" else "Create code",
                        onClick = viewModel::save,
                        loading = uiState.isSaving,
                        enabled = !uiState.isDeleting,
                        modifier = Modifier
                            .readableWidth()
                            .padding(horizontal = AppDimens.ScreenPadding, vertical = 14.dp)
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                uiState.isLoading -> LoadingView()
                uiState.errorMessage != null -> ErrorView(
                    message = uiState.errorMessage.orEmpty(),
                    onRetry = viewModel::retry
                )

                else -> PromoCodeForm(uiState, viewModel)
            }
        }
    }

    if (uiState.showDatePicker) {
        ExpiryDatePicker(
            initialMillis = viewModel.expiryPickerMillis(),
            todayMillis = viewModel.todayPickerMillis(),
            onPicked = viewModel::onExpiryPicked,
            onDismiss = viewModel::dismissDatePicker
        )
    }

    if (uiState.showDeleteDialog) {
        ConfirmationDialog(
            title = "Delete ${uiState.form.code}?",
            message = "Clients won't be able to use this code anymore. Orders that already used it keep their discount.",
            confirmLabel = if (uiState.isDeleting) "Deleting…" else "Delete",
            style = ConfirmationStyle.Destructive,
            confirmEnabled = !uiState.isDeleting,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDeleteDialog
        )
    }
}

@Composable
private fun PromoCodeForm(uiState: PromoCodeEditUiState, viewModel: PromoCodeEditViewModel) {
    val form = uiState.form
    val errors = uiState.fieldErrors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .readableWidth()
                .padding(horizontal = AppDimens.ScreenPadding, vertical = 12.dp)
        ) {
            AppCard {
                AppTextField(
                    value = form.code,
                    onValueChange = viewModel::onCodeChange,
                    label = "Code",
                    placeholder = "e.g. WINTER20",
                    leadingIcon = Icons.Rounded.LocalOffer,
                    enabled = !uiState.isEditing,
                    error = errors[PromoField.CODE],
                    supportingText = if (uiState.isEditing) "The code can't be changed"
                    else "Letters and numbers only. It can't be changed later.",
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii
                    )
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = form.percentage,
                    onValueChange = viewModel::onPercentageChange,
                    label = "Discount percentage",
                    leadingIcon = Icons.Rounded.Percent,
                    error = errors[PromoField.PERCENTAGE],
                    supportingText = "Between 1 and 90",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            SectionLabel("Limits (optional)")
            AppCard {
                ExpiryRow(
                    expiresAt = form.expiresAt,
                    error = errors[PromoField.EXPIRY],
                    onPick = viewModel::openDatePicker,
                    onClear = viewModel::clearExpiry
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = form.minOrderTotal,
                    onValueChange = viewModel::onMinOrderChange,
                    label = "Minimum order ($)",
                    error = errors[PromoField.MIN_ORDER],
                    supportingText = "Compared to the subtotal, before delivery",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = form.maxUses,
                    onValueChange = viewModel::onMaxUsesChange,
                    label = "Maximum uses",
                    error = errors[PromoField.MAX_USES],
                    supportingText = if (uiState.isEditing) {
                        "Used ${uiState.usedCount} time${if (uiState.usedCount == 1) "" else "s"} so far. Leave empty for unlimited."
                    } else "Leave empty for unlimited",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            SectionLabel("Options")
            AppCard {
                SwitchRow(
                    title = "One use per customer",
                    subtitle = "Each client can use this code only once",
                    checked = form.onePerCustomer,
                    onCheckedChange = viewModel::onOnePerCustomerChange
                )
                Spacer(Modifier.height(8.dp))
                SwitchRow(
                    title = "Active",
                    subtitle = "Inactive codes can't be applied at checkout",
                    checked = form.active,
                    onCheckedChange = viewModel::onActiveChange
                )
            }

            if (uiState.isEditing) {
                Spacer(Modifier.height(24.dp))
                SecondaryButton(
                    text = "Delete code",
                    icon = Icons.Rounded.DeleteOutline,
                    onClick = viewModel::onDeleteClick,
                    enabled = !uiState.isBusy,
                    contentColor = AppColors.Cancelled,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = AppTextStyles.Subtitle,
        modifier = Modifier.padding(top = 20.dp, bottom = 10.dp)
    )
}

@Composable
private fun ExpiryRow(
    expiresAt: Long?,
    error: String?,
    onPick: () -> Unit,
    onClear: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppShapes.CardSmall)
                .border(
                    1.dp,
                    if (error != null) AppColors.Cancelled else AppColors.Outline,
                    AppShapes.CardSmall
                )
                .clickable(onClick = onPick)
                .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = AppColors.Terracotta
            )
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
            ) {
                Text("Expiry date", style = AppTextStyles.Caption)
                Text(
                    expiresAt?.let { "Valid until the end of ${ClientFormat.date(it)}" }
                        ?: "No expiry",
                    style = AppTextStyles.Label
                )
            }
            if (expiresAt != null) {
                IconButton(onClick = onClear) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Remove expiry date",
                        tint = AppColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        if (error != null) {
            Text(
                error,
                style = AppTextStyles.Caption.copy(color = AppColors.Cancelled),
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppShapes.CardSmall)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppTextStyles.Label)
            Text(subtitle, style = AppTextStyles.Caption)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AppColors.OnTerracotta,
                checkedTrackColor = AppColors.Terracotta
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpiryDatePicker(
    initialMillis: Long?,
    todayMillis: Long,
    onPicked: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis?.takeIf { it >= todayMillis },
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis >= todayMillis
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { onPicked(state.selectedDateMillis) },
                enabled = state.selectedDateMillis != null
            ) {
                Text("OK", color = AppColors.Terracotta)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AppColors.TextMuted)
            }
        },
        colors = DatePickerDefaults.colors(containerColor = AppColors.Surface)
    ) {
        DatePicker(
            state = state,
            colors = DatePickerDefaults.colors(
                containerColor = AppColors.Surface,
                selectedDayContainerColor = AppColors.Terracotta,
                todayDateBorderColor = AppColors.Terracotta,
                todayContentColor = AppColors.Terracotta
            )
        )
    }
}
