package com.example.tamisknits.features.admin.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.HeadsetMic
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.tamisknits.features.client.common.ClientFormat
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppDimens
import com.example.tamisknits.theme.AppShapes
import com.example.tamisknits.theme.AppTextStyles
import com.example.tamisknits.ui.components.AppCard
import com.example.tamisknits.ui.components.AppChip
import com.example.tamisknits.ui.components.EmptyState
import com.example.tamisknits.ui.components.ErrorView
import com.example.tamisknits.ui.components.PageHeader
import com.example.tamisknits.ui.components.SectionHeader
import com.example.tamisknits.ui.components.ShimmerBox
import com.example.tamisknits.ui.components.StatusPill

@Composable
fun DashboardPage(
    viewModel: DashboardViewModel,
    onOpenOrders: () -> Unit,
    onOpenCustomRequests: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenProducts: () -> Unit,
    onEditProduct: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Cream)
    ) {
        PageHeader(
            title = uiState.greeting.ifBlank { "Dashboard" },
            subtitle = uiState.dateLabel
        )

        when {
            uiState.isLoading -> DashboardSkeleton()
            uiState.errorMessage != null -> ErrorView(
                message = uiState.errorMessage.orEmpty(),
                onRetry = viewModel::retry
            )

            else -> DashboardContent(
                uiState = uiState,
                onPeriodSelected = viewModel::onPeriodSelected,
                onBarTapped = viewModel::onBarSelected,
                onAttentionClick = { kind ->
                    when (kind) {
                        AttentionKind.PENDING_ORDERS, AttentionKind.DELIVERY_ISSUES -> onOpenOrders()
                        AttentionKind.NEW_CUSTOM_REQUESTS -> onOpenCustomRequests()
                        AttentionKind.OPEN_TICKETS -> onOpenSupport()
                        AttentionKind.LOW_STOCK -> onOpenProducts()
                    }
                },
                onEditProduct = onEditProduct
            )
        }
    }
}

@Composable
private fun DashboardContent(
    uiState: DashboardUiState,
    onPeriodSelected: (DashboardPeriod) -> Unit,
    onBarTapped: (Int) -> Unit,
    onAttentionClick: (AttentionKind) -> Unit,
    onEditProduct: (String) -> Unit
) {
    val stats = uiState.stats
    LazyColumn(
        contentPadding = PaddingValues(
            start = AppDimens.ScreenPadding,
            end = AppDimens.ScreenPadding,
            top = 4.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "period") {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DashboardPeriod.entries.forEach { period ->
                    AppChip(
                        label = period.label,
                        selected = uiState.period == period,
                        onClick = { onPeriodSelected(period) }
                    )
                }
            }
        }

        item(key = "kpis") { KpiGrid(stats.kpis) }

        item(key = "attention") {
            AppCard {
                SectionHeader(title = "Needs attention")
                Spacer(Modifier.height(8.dp))
                if (stats.attention.isEmpty()) {
                    Text("All caught up ✨", style = AppTextStyles.BodySmall)
                } else {
                    stats.attention.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = AppColors.OutlineSoft)
                        AttentionRow(item, onClick = { onAttentionClick(item.kind) })
                    }
                }
            }
        }

        item(key = "revenue") {
            AppCard {
                SectionHeader(
                    title = "Revenue",
                    subtitle = "${uiState.period.label} · tap a bar for its total"
                )
                Spacer(Modifier.height(12.dp))
                if (stats.revenueBars.all { it.value <= 0.0 }) {
                    SectionEmpty("📈", "No delivered orders in this period yet")
                } else {
                    RevenueBarChart(
                        bars = stats.revenueBars,
                        selectedIndex = uiState.selectedBar,
                        onBarTapped = onBarTapped
                    )
                }
            }
        }

        item(key = "bestSellers") {
            AppCard {
                SectionHeader(title = "Best sellers", subtitle = uiState.period.label)
                Spacer(Modifier.height(8.dp))
                if (stats.bestSellers.isEmpty()) {
                    SectionEmpty("🧶", "No sales in this period yet")
                } else {
                    stats.bestSellers.forEachIndexed { index, seller ->
                        if (index > 0) HorizontalDivider(color = AppColors.OutlineSoft)
                        BestSellerRow(rank = index + 1, seller = seller)
                    }
                }
            }
        }

        item(key = "lowStock") {
            AppCard {
                SectionHeader(title = "Low stock", subtitle = "3 or fewer left")
                Spacer(Modifier.height(8.dp))
                if (stats.lowStock.isEmpty()) {
                    SectionEmpty("📦", "Every variant is well stocked")
                } else {
                    stats.lowStock.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = AppColors.OutlineSoft)
                        LowStockRow(item, onClick = { onEditProduct(item.productId) })
                    }
                }
            }
        }

        item(key = "deliveries") {
            AppCard {
                SectionHeader(title = "Deliveries")
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DeliveryStat(
                        label = "Out for delivery now",
                        value = stats.outForDelivery,
                        modifier = Modifier.weight(1f)
                    )
                    DeliveryStat(
                        label = "Delivered today",
                        value = stats.deliveredToday,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

// 2x2 on normal phones; on very narrow screens the tiles wrap to one per row.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KpiGrid(kpis: DashboardKpis) {
    FlowRow(
        maxItemsInEachRow = 2,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        val tile = Modifier
            .weight(1f)
            .widthIn(min = 140.dp)
        KpiTile("Revenue", ClientFormat.price(kpis.revenue), tile)
        KpiTile("Orders", kpis.orderCount.toString(), tile)
        KpiTile(
            "Avg. order value",
            kpis.averageOrderValue?.let { ClientFormat.price(it) } ?: "—",
            tile
        )
        KpiTile("Pending", kpis.pendingCount.toString(), tile, highlight = kpis.pendingCount > 0)
    }
}

@Composable
private fun KpiTile(label: String, value: String, modifier: Modifier, highlight: Boolean = false) {
    AppCard(modifier = modifier) {
        Text(label, style = AppTextStyles.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(6.dp))
        Text(
            value,
            style = AppTextStyles.Title.copy(
                color = if (highlight) AppColors.Pending else AppColors.TextDark
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AttentionRow(item: AttentionItem, onClick: () -> Unit) {
    val (icon, color) = attentionStyle(item.kind)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.12f))
                .padding(7.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(item.kind.label, style = AppTextStyles.Label, modifier = Modifier.weight(1f))
        StatusPill(item.count.toString(), color)
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = AppColors.TextMuted)
    }
}

private fun attentionStyle(kind: AttentionKind): Pair<ImageVector, androidx.compose.ui.graphics.Color> =
    when (kind) {
        AttentionKind.PENDING_ORDERS -> Icons.Outlined.HourglassTop to AppColors.Pending
        AttentionKind.DELIVERY_ISSUES -> Icons.Outlined.ReportProblem to AppColors.Cancelled
        AttentionKind.NEW_CUSTOM_REQUESTS -> Icons.Outlined.AutoAwesome to AppColors.Terracotta
        AttentionKind.OPEN_TICKETS -> Icons.Outlined.HeadsetMic to AppColors.Active
        AttentionKind.LOW_STOCK -> Icons.Outlined.Inventory2 to AppColors.MarigoldGold
    }

@Composable
private fun BestSellerRow(rank: Int, seller: BestSeller) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$rank", style = AppTextStyles.Label, modifier = Modifier.width(20.dp))
        AsyncImage(
            model = seller.imageUrl.ifBlank { null },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(AppShapes.CardSmall)
                .background(AppColors.SurfaceMuted)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            seller.name,
            style = AppTextStyles.Label,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text("${seller.quantity} sold", style = AppTextStyles.Caption)
    }
}

@Composable
private fun LowStockRow(item: LowStockItem, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                item.productName.ifBlank { "Unnamed product" },
                style = AppTextStyles.Label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val variant =
                listOf(item.color, item.size).filter { it.isNotBlank() }.joinToString(" · ")
            if (variant.isNotBlank()) Text(variant, style = AppTextStyles.Caption)
        }
        Spacer(Modifier.width(8.dp))
        StatusPill(
            if (item.stock <= 0) "Out of stock" else "${item.stock} left",
            if (item.stock <= 0) AppColors.Cancelled else AppColors.Pending
        )
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = AppColors.TextMuted)
    }
}

@Composable
private fun DeliveryStat(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(AppShapes.CardSmall)
            .background(AppColors.SurfaceMuted)
            .padding(14.dp)
    ) {
        Icon(
            Icons.Outlined.LocalShipping,
            contentDescription = null,
            tint = AppColors.Terracotta,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(value.toString(), style = AppTextStyles.Title)
        Text(label, style = AppTextStyles.Caption)
    }
}

// EmptyState fills its parent, so it gets a fixed-height box inside the cards.
@Composable
private fun SectionEmpty(emoji: String, message: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        EmptyState(emoji = emoji, message = message)
    }
}

@Composable
private fun DashboardSkeleton() {
    Column(
        Modifier.padding(horizontal = AppDimens.ScreenPadding, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ShimmerBox(
            Modifier
                .width(260.dp)
                .height(36.dp)
        )
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) {
                    ShimmerBox(
                        Modifier
                            .weight(1f)
                            .height(84.dp)
                    )
                }
            }
        }
        ShimmerBox(
            Modifier
                .fillMaxWidth()
                .height(160.dp)
        )
        ShimmerBox(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
        )
    }
}
