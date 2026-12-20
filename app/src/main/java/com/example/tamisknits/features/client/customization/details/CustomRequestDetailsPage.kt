package com.example.tamisknits.features.client.customization.details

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
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Phone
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.tamisknits.dialogs.ConfirmationDialog
import com.example.tamisknits.dialogs.ConfirmationStyle
import com.example.tamisknits.features.client.cart.PriceSummary
import com.example.tamisknits.features.client.checkout.CheckoutField
import com.example.tamisknits.features.client.common.ClientFormat
import com.example.tamisknits.features.client.ui.components.AddressStep
import com.example.tamisknits.features.client.ui.components.PaymentOption
import com.example.tamisknits.features.client.ui.components.StepHeader
import com.example.tamisknits.models.ClientCustomizationRequest
import com.example.tamisknits.models.CustomizationStatuses
import com.example.tamisknits.models.OrderStatuses
import com.example.tamisknits.models.PaymentMethods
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
import com.example.tamisknits.ui.components.OfflineBanner
import com.example.tamisknits.ui.components.PrimaryButton
import com.example.tamisknits.ui.components.RequestTimeline
import com.example.tamisknits.ui.components.ScreenTopBar
import com.example.tamisknits.ui.components.SecondaryButton
import com.example.tamisknits.ui.components.StatusPill
import com.example.tamisknits.ui.components.readableWidth

@Composable
fun CustomRequestDetailsPage(
    viewModel: CustomRequestDetailsViewModel,
    onBack: () -> Unit,
    onTrackOrder: (orderId: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    MessageEffect(uiState.message, snackbarHostState, onShown = viewModel::consumeMessage)

    val isQuoted = uiState.request?.status == CustomizationStatuses.QUOTED
    val isPlacing = uiState.orderSheet?.isPlacing == true

    Scaffold(
        containerColor = AppColors.Surface,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { AppSnackbarHost(snackbarHostState) },
        topBar = { ScreenTopBar(title = "Custom request", onBack = onBack) },
        bottomBar = {
            if (uiState.canPlaceOrder && !isQuoted) {
                // Accepted earlier, before accepting created an order.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(AppColors.Surface)
                        .navigationBarsPadding()
                        .padding(horizontal = AppDimens.ScreenPadding, vertical = 12.dp)
                ) {
                    PrimaryButton(
                        text = "Place this order",
                        onClick = viewModel::openOrderSheet,
                        loading = isPlacing,
                        enabled = !isPlacing,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else if (isQuoted) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(AppColors.Surface)
                        .navigationBarsPadding()
                        .padding(horizontal = AppDimens.ScreenPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SecondaryButton(
                        text = "Decline",
                        onClick = viewModel::askDecline,
                        enabled = !uiState.isResponding && !isPlacing,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryButton(
                        text = "Accept quote",
                        onClick = viewModel::openOrderSheet,
                        loading = uiState.isResponding || isPlacing,
                        enabled = !uiState.isResponding && !isPlacing && uiState.canPlaceOrder,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            OfflineBanner(uiState.isOffline)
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
                    message = "This request is no longer available."
                )

                else -> DetailsContent(
                    request = request,
                    productName = uiState.productName,
                    uiState = uiState,
                    onTrackOrder = onTrackOrder
                )
            }
        }
    }

    if (uiState.confirmAccept == false) {
        ConfirmationDialog(
            title = "Decline this quote?",
            message = "The shop won't make this bag. You can always send a new request.",
            confirmLabel = "Decline",
            style = ConfirmationStyle.Destructive,
            onConfirm = viewModel::confirmRespond,
            onDismiss = viewModel::dismissRespond
        )
    }

    uiState.orderSheet?.let { sheet ->
        PlaceOrderSheet(
            uiState = uiState,
            sheet = sheet,
            isQuoted = isQuoted,
            viewModel = viewModel
        )
    }
}

// Accepting a quote (or placing the order of an older accepted request): address, phone,
// cash on delivery and the total (quote + delivery), with the same building blocks as checkout.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceOrderSheet(
    uiState: CustomRequestDetailsUiState,
    sheet: OrderSheetState,
    isQuoted: Boolean,
    viewModel: CustomRequestDetailsViewModel
) {
    val view = uiState.sheetView(sheet)
    ModalBottomSheet(
        onDismissRequest = viewModel::dismissOrderSheet,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = AppDimens.ScreenPadding)
                .padding(bottom = 16.dp)
        ) {
            Text(
                if (isQuoted) "Accept quote and order" else "Place this order",
                style = AppTextStyles.Title
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Your bag is made to order and delivered to you when it's ready.",
                style = AppTextStyles.BodySmall
            )
            Spacer(Modifier.height(20.dp))

            StepHeader(1, "Delivery address")
            AddressStep(
                addresses = uiState.addresses,
                selectedAddressId = view.selectedAddressId,
                isAddingNewAddress = view.isAddingNewAddress,
                addressForm = view.addressForm,
                saveNewAddress = sheet.saveNewAddress,
                fullNameError = sheet.fieldErrors[CheckoutField.FULL_NAME],
                streetError = sheet.fieldErrors[CheckoutField.STREET],
                cityError = sheet.fieldErrors[CheckoutField.CITY],
                onSelectAddress = viewModel::selectAddress,
                onStartNewAddress = viewModel::startNewAddress,
                onCancelNewAddress = viewModel::cancelNewAddress,
                onAddressFormChange = viewModel::onAddressFormChange,
                onSaveNewAddressChange = viewModel::onSaveNewAddressChange
            )

            Spacer(Modifier.height(24.dp))
            StepHeader(2, "Contact phone")
            AppTextField(
                value = view.phone,
                onValueChange = viewModel::onPhoneChange,
                label = "Phone number for the courier",
                leadingIcon = Icons.Rounded.Phone,
                error = sheet.fieldErrors[CheckoutField.PHONE],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )

            Spacer(Modifier.height(24.dp))
            StepHeader(3, "Payment")
            PaymentOption(
                title = PaymentMethods.label(PaymentMethods.CASH_ON_DELIVERY),
                subtitle = "Pay in cash when your order arrives",
                selected = true,
                onClick = {}
            )

            uiState.pricing?.let { pricing ->
                Spacer(Modifier.height(24.dp))
                StepHeader(4, "Total")
                PriceSummary(pricing = pricing)
            }

            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = uiState.pricing?.let { "Place order · ${ClientFormat.price(it.total)}" }
                    ?: "Place order",
                onClick = viewModel::placeOrder,
                loading = sheet.isPlacing,
                enabled = !sheet.isPlacing,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DetailsContent(
    request: ClientCustomizationRequest,
    productName: String?,
    uiState: CustomRequestDetailsUiState,
    onTrackOrder: (String) -> Unit
) {
    val data = request.request
    val uriHandler = LocalUriHandler.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(AppDimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Status
        AppCard(Modifier.readableWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    productName?.let { "Custom $it" } ?: "Custom bag",
                    style = AppTextStyles.Subtitle,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    CustomizationStatuses.label(data.status),
                    AppColors.customizationStatusColor(data.status)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                CustomizationStatuses.clientDescription(data.status),
                style = AppTextStyles.BodySmall
            )
            if (uiState.canPlaceOrder && data.status == CustomizationStatuses.ACCEPTED) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Place the order to choose where we deliver your bag.",
                    style = AppTextStyles.BodySmall.copy(color = AppColors.Terracotta)
                )
            }
        }

        // The order created from this quote
        if (data.orderId.isNotBlank()) {
            LinkedOrderCard(
                orderId = data.orderId,
                orderStatus = uiState.order?.order?.status,
                isCancelled = uiState.isOrderCancelled,
                onTrackOrder = { onTrackOrder(data.orderId) },
                modifier = Modifier.readableWidth()
            )
        }

        // Quote (only while quoted, or once accepted / in progress / completed so they can see what they agreed to)
        val showQuote = data.quotedPrice > 0.0 && data.status in listOf(
            CustomizationStatuses.QUOTED,
            CustomizationStatuses.ACCEPTED,
            CustomizationStatuses.IN_PROGRESS,
            CustomizationStatuses.COMPLETED,
            CustomizationStatuses.DECLINED
        )
        if (showQuote) {
            AppCard(Modifier.readableWidth(), color = AppColors.SurfaceMuted, elevated = false) {
                Text("The shop's quote", style = AppTextStyles.Subtitle)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(ClientFormat.price(data.quotedPrice), style = AppTextStyles.PriceLarge)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "· ready in about ${data.estimatedDays} day${if (data.estimatedDays == 1) "" else "s"}",
                        style = AppTextStyles.BodySmall
                    )
                }
                if (data.adminNote.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Note from the shop", style = AppTextStyles.Caption)
                    Text(data.adminNote, style = AppTextStyles.Body)
                }
            }
        }

        // Rejection note
        if (data.status == CustomizationStatuses.REJECTED && data.adminNote.isNotBlank()) {
            AppCard(Modifier.readableWidth(), color = AppColors.ErrorRedSoft, elevated = false) {
                Text("Note from the shop", style = AppTextStyles.Subtitle)
                Spacer(Modifier.height(6.dp))
                Text(data.adminNote, style = AppTextStyles.Body)
            }
        }

        // What they asked for
        AppCard(Modifier.readableWidth()) {
            Text("Your request", style = AppTextStyles.Subtitle)
            Spacer(Modifier.height(8.dp))
            Text("Sent ${ClientFormat.date(request.createdAt)}", style = AppTextStyles.Caption)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (data.colorPreference.isNotBlank()) {
                    Box(
                        Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(AppColors.swatch(data.colorPreference))
                            .border(1.dp, AppColors.Outline, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(data.colorPreference, style = AppTextStyles.LabelSmall)
                }
                if (data.sizePreference.isNotBlank()) {
                    Text(
                        (if (data.colorPreference.isNotBlank()) "  ·  " else "") + data.sizePreference,
                        style = AppTextStyles.LabelSmall
                    )
                }
            }
            if (data.details.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(data.details, style = AppTextStyles.Body)
            }
            if (request.referenceImageUrl.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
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

        // Timeline
        AppCard(Modifier.readableWidth()) {
            Text("Progress", style = AppTextStyles.Subtitle)
            Spacer(Modifier.height(12.dp))
            RequestTimeline(CustomizationStatuses.timeline(data, request.createdAt))
        }
    }
}

// "Order #XXXXXXXX" with its status. A cancelled order stays cancelled: the request isn't
// re-ordered, the client sends a new request instead.
@Composable
private fun LinkedOrderCard(
    orderId: String,
    orderStatus: String?,
    isCancelled: Boolean,
    onTrackOrder: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Your order", style = AppTextStyles.Caption)
                Text("Order #${orderId.take(8).uppercase()}", style = AppTextStyles.Subtitle)
            }
            if (isCancelled) {
                StatusPill("Order cancelled", AppColors.orderStatusColor(OrderStatuses.CANCELLED))
            } else if (orderStatus != null) {
                StatusPill(
                    OrderStatuses.label(orderStatus),
                    AppColors.orderStatusColor(orderStatus)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (isCancelled) {
            Text(
                "Send a new request if you'd still like this bag.",
                style = AppTextStyles.BodySmall
            )
        } else {
            SecondaryButton(
                text = "Track order",
                onClick = onTrackOrder,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
