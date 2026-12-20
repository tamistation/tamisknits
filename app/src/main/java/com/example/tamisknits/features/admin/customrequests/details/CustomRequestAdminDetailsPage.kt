package com.example.tamisknits.features.admin.customrequests.details

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.tamisknits.dialogs.ConfirmationDialog
import com.example.tamisknits.dialogs.ConfirmationStyle
import com.example.tamisknits.features.admin.customrequests.QuoteField
import com.example.tamisknits.features.client.common.ClientFormat
import com.example.tamisknits.features.delivery.common.DeliveryContact
import com.example.tamisknits.models.ClientCustomizationRequest
import com.example.tamisknits.models.CustomizationStatuses
import com.example.tamisknits.models.OrderStatuses
import com.example.tamisknits.models.Orders
import com.example.tamisknits.models.User
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppDimens
import com.example.tamisknits.theme.AppShapes
import com.example.tamisknits.theme.AppTextStyles
import com.example.tamisknits.ui.components.AppCard
import com.example.tamisknits.ui.components.AppSnackbarHost
import com.example.tamisknits.ui.components.AppTextField
import com.example.tamisknits.ui.components.EmptyView
import com.example.tamisknits.ui.components.ErrorView
import com.example.tamisknits.ui.components.LoadingView
import com.example.tamisknits.ui.components.MessageEffect
import com.example.tamisknits.ui.components.PrimaryButton
import com.example.tamisknits.ui.components.RequestTimeline
import com.example.tamisknits.ui.components.ScreenTopBar
import com.example.tamisknits.ui.components.SecondaryButton
import com.example.tamisknits.ui.components.StatusPill

@Composable
fun CustomRequestAdminDetailsPage(
    viewModel: CustomRequestAdminDetailsViewModel,
    onBackClick: () -> Unit,
    onOpenOrder: (orderId: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    MessageEffect(uiState.message, snackbarHostState, onShown = viewModel::consumeMessage)

    Scaffold(
        containerColor = AppColors.Cream,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { AppSnackbarHost(snackbarHostState) },
        topBar = { ScreenTopBar(title = "Custom request", onBack = onBackClick) },
        bottomBar = {
            uiState.request?.let { request ->
                ActionBar(
                    status = request.status,
                    isSaving = uiState.isSaving,
                    onSendQuote = viewModel::openQuoteSheet,
                    onReject = viewModel::openReject,
                    onStart = { viewModel.askAction(AdminRequestAction.START_MAKING) },
                    onComplete = { viewModel.askAction(AdminRequestAction.MARK_COMPLETED) }
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            val request = uiState.request
            when {
                uiState.isLoading -> LoadingView()
                uiState.errorMessage != null -> ErrorView(
                    uiState.errorMessage.orEmpty(),
                    viewModel::retry
                )

                request == null -> EmptyView(
                    icon = Icons.Rounded.SearchOff,
                    title = "Request not found",
                    message = "It may have been deleted."
                )

                else -> DetailsContent(
                    request = request,
                    client = uiState.client,
                    productName = uiState.productName,
                    linkedOrder = uiState.linkedOrder,
                    onOpenOrder = onOpenOrder
                )
            }
        }
    }

    uiState.quoteForm?.let { form ->
        QuoteSheet(
            form = form,
            isEdit = uiState.request?.status == CustomizationStatuses.QUOTED,
            isSaving = uiState.isSaving,
            onChange = viewModel::onQuoteChange,
            onSubmit = viewModel::submitQuote,
            onDismiss = viewModel::dismissQuoteSheet
        )
    }

    uiState.rejectNote?.let { note ->
        ConfirmationDialog(
            title = "Reject this request?",
            message = "Tell the client why the shop can't make it." +
                    (uiState.rejectError?.let { "\n\n$it" } ?: ""),
            confirmLabel = "Reject",
            inputValue = note,
            inputPlaceholder = "Reason (shown to the client)",
            onInputChange = viewModel::onRejectNoteChange,
            confirmEnabled = note.isNotBlank() && !uiState.isSaving,
            onConfirm = viewModel::confirmReject,
            onDismiss = viewModel::dismissReject
        )
    }

    uiState.pendingAction?.let { action ->
        val start = action == AdminRequestAction.START_MAKING
        ConfirmationDialog(
            title = if (start) "Start making?" else "Mark as completed?",
            message = if (start) "The client will see that their bag is being made."
            else "The client will see that their bag is ready.",
            confirmLabel = if (start) "Start making" else "Mark completed",
            style = ConfirmationStyle.Positive,
            onConfirm = viewModel::confirmAction,
            onDismiss = viewModel::dismissAction
        )
    }
}

@Composable
private fun DetailsContent(
    request: ClientCustomizationRequest,
    client: User?,
    productName: String?,
    linkedOrder: Orders?,
    onOpenOrder: (String) -> Unit
) {
    val data = request.request
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(AppDimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Status + request
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Submitted", style = AppTextStyles.Caption)
                    Text(ClientFormat.dateTime(request.createdAt), style = AppTextStyles.Label)
                }
                StatusPill(
                    CustomizationStatuses.label(data.status),
                    AppColors.customizationStatusColor(data.status)
                )
            }
            Spacer(Modifier.height(14.dp))
            InfoRow("Colour") {
                if (data.colorPreference.isNotBlank()) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(AppColors.swatch(data.colorPreference))
                            .border(1.dp, AppColors.Outline, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(data.colorPreference.ifBlank { "Not specified" }, style = AppTextStyles.Label)
            }
            InfoRow("Size") {
                Text(data.sizePreference.ifBlank { "Not specified" }, style = AppTextStyles.Label)
            }
            if (data.productId.isNotBlank()) {
                InfoRow("Based on") {
                    Text(productName ?: "Product unavailable", style = AppTextStyles.Label)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Details", style = AppTextStyles.Caption)
            Text(data.details.ifBlank { "No details given" }, style = AppTextStyles.Body)
        }

        // Reference image / link
        if (request.referenceImageUrl.isNotBlank()) {
            AppCard {
                Text("Reference", style = AppTextStyles.Subtitle)
                Spacer(Modifier.height(10.dp))
                var imageFailed by remember(request.referenceImageUrl) { mutableStateOf(false) }
                if (!imageFailed) {
                    AsyncImage(
                        model = request.referenceImageUrl,
                        contentDescription = "Reference image",
                        contentScale = ContentScale.Crop,
                        onError = { imageFailed = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .clip(AppShapes.Image)
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(AppShapes.CardSmall)
                        .background(AppColors.SurfaceMuted)
                        .clickable { runCatching { uriHandler.openUri(request.referenceImageUrl) } }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Link,
                        null,
                        tint = AppColors.Terracotta,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        request.referenceImageUrl.removePrefix("https://").removePrefix("http://"),
                        style = AppTextStyles.Caption.copy(color = AppColors.Terracotta),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Client
        AppCard {
            Text("Client", style = AppTextStyles.Subtitle)
            Spacer(Modifier.height(8.dp))
            Text(client?.name?.ifBlank { null } ?: "Unknown client", style = AppTextStyles.Label)
            Text(client?.phone?.ifBlank { null } ?: "No phone number",
                style = AppTextStyles.Caption)
            val phone = client?.phone.orEmpty()
            if (phone.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                SecondaryButton(
                    text = "Call",
                    icon = Icons.Rounded.Call,
                    onClick = { DeliveryContact.dial(context, phone) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Quote / shop note
        if (data.quotedPrice > 0.0 || data.adminNote.isNotBlank()) {
            AppCard {
                Text(
                    if (data.status == CustomizationStatuses.REJECTED) "Rejection note" else "Quote",
                    style = AppTextStyles.Subtitle
                )
                Spacer(Modifier.height(8.dp))
                if (data.status != CustomizationStatuses.REJECTED && data.quotedPrice > 0.0) {
                    InfoRow("Price") {
                        Text(
                            ClientFormat.price(data.quotedPrice),
                            style = AppTextStyles.Price
                        )
                    }
                    InfoRow("Estimated time") {
                        Text(
                            "${data.estimatedDays} day${if (data.estimatedDays == 1) "" else "s"}",
                            style = AppTextStyles.Label
                        )
                    }
                }
                if (data.adminNote.isNotBlank()) {
                    Text(data.adminNote, style = AppTextStyles.Body)
                }
            }
        }

        // The order the client placed when accepting the quote
        if (data.orderId.isNotBlank()) {
            val isCancelled = linkedOrder?.status == OrderStatuses.CANCELLED
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Linked order", style = AppTextStyles.Caption)
                        Text(
                            "Order #${data.orderId.take(8).uppercase()}",
                            style = AppTextStyles.Subtitle
                        )
                    }
                    if (isCancelled) {
                        StatusPill(
                            "Order cancelled",
                            AppColors.orderStatusColor(OrderStatuses.CANCELLED)
                        )
                    } else if (linkedOrder != null) {
                        StatusPill(
                            OrderStatuses.label(linkedOrder.status),
                            AppColors.orderStatusColor(linkedOrder.status)
                        )
                    }
                }
                if (isCancelled) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "The client cancelled this order. They can send a new request.",
                        style = AppTextStyles.BodySmall
                    )
                }
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    text = "Open order summary",
                    onClick = { onOpenOrder(data.orderId) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Timeline
        AppCard {
            Text("Timeline", style = AppTextStyles.Subtitle)
            Spacer(Modifier.height(12.dp))
            RequestTimeline(CustomizationStatuses.timeline(data, request.createdAt))
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = AppTextStyles.Caption, modifier = Modifier.width(110.dp))
        Row(verticalAlignment = Alignment.CenterVertically) { value() }
    }
}

@Composable
private fun ActionBar(
    status: String,
    isSaving: Boolean,
    onSendQuote: () -> Unit,
    onReject: () -> Unit,
    onStart: () -> Unit,
    onComplete: () -> Unit
) {
    val content: (@Composable () -> Unit)? = when (status) {
        CustomizationStatuses.PENDING -> {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton(
                        text = "Reject",
                        icon = Icons.Rounded.Close,
                        onClick = onReject,
                        enabled = !isSaving,
                        contentColor = AppColors.ErrorRed,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryButton(
                        text = "Send quote",
                        onClick = onSendQuote,
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        CustomizationStatuses.QUOTED -> {
            {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.HourglassTop, null,
                            tint = AppColors.Pending, modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Waiting for client", style = AppTextStyles.Label)
                    }
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(
                        text = "Edit quote",
                        icon = Icons.Rounded.Edit,
                        onClick = onSendQuote,
                        enabled = !isSaving,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        CustomizationStatuses.ACCEPTED -> {
            {
                PrimaryButton(
                    "Start making",
                    onStart,
                    Modifier.fillMaxWidth(),
                    loading = isSaving,
                    enabled = !isSaving
                )
            }
        }

        CustomizationStatuses.IN_PROGRESS -> {
            {
                PrimaryButton(
                    "Mark completed",
                    onComplete,
                    Modifier.fillMaxWidth(),
                    loading = isSaving,
                    enabled = !isSaving
                )
            }
        }

        else -> null
    }
    if (content != null) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(AppColors.Surface)
                .navigationBarsPadding()
                .padding(horizontal = AppDimens.ScreenPadding, vertical = 12.dp)
        ) { content() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuoteSheet(
    form: QuoteForm,
    isEdit: Boolean,
    isSaving: Boolean,
    onChange: (QuoteForm) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
        shape = AppShapes.Sheet
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.ScreenPadding)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (isEdit) "Edit quote" else "Send quote", style = AppTextStyles.Title)
            AppTextField(
                value = form.price,
                onValueChange = { onChange(form.copy(price = it)) },
                label = "Price ($)",
                error = form.errors[QuoteField.PRICE],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            AppTextField(
                value = form.days,
                onValueChange = { onChange(form.copy(days = it.filter(Char::isDigit))) },
                label = "Estimated days",
                error = form.errors[QuoteField.DAYS],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            AppTextField(
                value = form.note,
                onValueChange = { onChange(form.copy(note = it)) },
                label = "Note for the client (optional)",
                error = form.errors[QuoteField.NOTE],
                singleLine = false,
                minLines = 3
            )
            PrimaryButton(
                text = if (isEdit) "Update quote" else "Send quote",
                onClick = onSubmit,
                loading = isSaving,
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
