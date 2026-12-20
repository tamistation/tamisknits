package com.example.tamisknits.features.admin.promocodes.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.tamisknits.features.client.common.ClientFormat
import com.example.tamisknits.models.PromoCode
import com.example.tamisknits.models.PromoCodeStatus
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppDimens
import com.example.tamisknits.theme.AppTextStyles
import com.example.tamisknits.ui.components.AppCard
import com.example.tamisknits.ui.components.CircleIconButton
import com.example.tamisknits.ui.components.EmptyView
import com.example.tamisknits.ui.components.ErrorView
import com.example.tamisknits.ui.components.LoadingView
import com.example.tamisknits.ui.components.ScreenTopBar
import com.example.tamisknits.ui.components.StatusPill

@Composable
fun PromoCodesAdminPage(
    viewModel: PromoCodesAdminViewModel,
    onCreateClick: () -> Unit,
    onCodeClick: (String) -> Unit,
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Cream)
    ) {
        ScreenTopBar(
            title = "Discount codes",
            onBack = onBackClick,
            actions = {
                CircleIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "New discount code",
                    onClick = onCreateClick
                )
            }
        )

        when {
            uiState.isLoading -> LoadingView()

            uiState.errorMessage != null -> ErrorView(
                message = uiState.errorMessage.orEmpty(),
                onRetry = viewModel::retry
            )

            uiState.codes.isEmpty() -> EmptyView(
                icon = Icons.Rounded.LocalOffer,
                title = "No discount codes yet",
                message = "Create a code clients can enter at checkout to get a percentage off.",
                actionLabel = "Create a code",
                onAction = onCreateClick
            )

            else -> LazyColumn(
                contentPadding = PaddingValues(AppDimens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.codes, key = { it.code }) { promo ->
                    PromoCodeCard(promo = promo, onClick = { onCodeClick(promo.code) })
                }
            }
        }
    }
}

@Composable
private fun PromoCodeCard(promo: PromoCode, onClick: () -> Unit) {
    val status = promo.status()
    AppCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(promo.code, style = AppTextStyles.Subtitle)
                Text("${promo.percentage}% off", style = AppTextStyles.Label)
            }
            StatusPill(status.label, statusColor(status))
        }
        Spacer(Modifier.height(8.dp))
        Text("Uses: ${promo.usesLabel}", style = AppTextStyles.BodySmall)
        val details = listOfNotNull(
            promo.minOrderTotal.takeIf { promo.hasMinOrder }
                ?.let { "Min. ${ClientFormat.price(it)}" },
            promo.expiresAt.takeIf { promo.hasExpiry }
                ?.let {
                    "${if (status == PromoCodeStatus.EXPIRED) "Expired" else "Expires"} ${
                        ClientFormat.date(
                            it
                        )
                    }"
                },
            "One per customer".takeIf { promo.onePerCustomer }
        )
        if (details.isNotEmpty()) {
            Text(details.joinToString("  ·  "), style = AppTextStyles.Caption)
        }
    }
}

private fun statusColor(status: PromoCodeStatus): Color = when (status) {
    PromoCodeStatus.ACTIVE -> AppColors.Delivered
    PromoCodeStatus.INACTIVE -> AppColors.TextMuted
    PromoCodeStatus.EXPIRED -> AppColors.Cancelled
    PromoCodeStatus.USED_UP -> AppColors.Pending
}
