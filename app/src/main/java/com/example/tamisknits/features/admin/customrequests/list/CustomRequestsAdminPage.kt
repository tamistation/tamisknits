package com.example.tamisknits.features.admin.customrequests.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.tamisknits.features.client.common.ClientFormat
import com.example.tamisknits.models.ClientCustomizationRequest
import com.example.tamisknits.models.CustomizationStatuses
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppDimens
import com.example.tamisknits.theme.AppTextStyles
import com.example.tamisknits.ui.components.AppCard
import com.example.tamisknits.ui.components.EmptyView
import com.example.tamisknits.ui.components.ErrorView
import com.example.tamisknits.ui.components.LoadingView
import com.example.tamisknits.ui.components.ScreenTopBar
import com.example.tamisknits.ui.components.StatusPill
import com.example.tamisknits.ui.components.TabsWithPendingBadge

@Composable
fun CustomRequestsAdminPage(
    viewModel: CustomRequestsAdminViewModel,
    onRequestClick: (String) -> Unit,
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Cream)
    ) {
        ScreenTopBar(title = "Custom requests", onBack = onBackClick)

        TabsWithPendingBadge(
            tabs = CustomRequestTab.entries,
            labels = CustomRequestTab.entries.map { it.label },
            selectedTab = uiState.selectedTab,
            onTabSelected = viewModel::onTabSelected,
            pendingTab = CustomRequestTab.NEW,
            pendingCount = uiState.pendingCount
        )

        when {
            uiState.isLoading -> LoadingView()

            uiState.errorMessage != null -> ErrorView(
                message = uiState.errorMessage.orEmpty(),
                onRetry = viewModel::retry
            )

            uiState.visibleRequests.isEmpty() -> EmptyView(
                icon = Icons.Rounded.AutoAwesome,
                title = "Nothing here",
                message = "No ${uiState.selectedTab.label.lowercase()} custom requests."
            )

            else -> LazyColumn(
                contentPadding = PaddingValues(AppDimens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.visibleRequests, key = { it.requestId }) { request ->
                    AdminRequestCard(
                        request = request,
                        clientName = uiState.clientNames[request.request.clientId].orEmpty(),
                        onClick = { onRequestClick(request.requestId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminRequestCard(
    request: ClientCustomizationRequest,
    clientName: String,
    onClick: () -> Unit
) {
    val data = request.request
    AppCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(clientName.ifBlank { "Loading…" }, style = AppTextStyles.Subtitle)
                Text(ClientFormat.date(request.createdAt), style = AppTextStyles.Caption)
            }
            StatusPill(
                CustomizationStatuses.label(data.status),
                AppColors.customizationStatusColor(data.status)
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (data.colorPreference.isNotBlank()) {
                Box(
                    Modifier
                        .size(14.dp)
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
            Spacer(Modifier.height(6.dp))
            Text(
                data.details,
                style = AppTextStyles.BodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
