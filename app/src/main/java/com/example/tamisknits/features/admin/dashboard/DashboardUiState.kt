package com.example.tamisknits.features.admin.dashboard

enum class DashboardPeriod(val label: String) {
    TODAY("Today"),
    WEEK("This week"),
    MONTH("This month")
}

data class DashboardKpis(
    val revenue: Double = 0.0,
    val orderCount: Int = 0,
    // null when nothing was delivered in the period ("—")
    val averageOrderValue: Double? = null,
    // Current, not period-based
    val pendingCount: Int = 0
)

enum class AttentionKind(val label: String) {
    PENDING_ORDERS("Orders waiting for confirmation"),
    DELIVERY_ISSUES("Delivery issues"),
    NEW_CUSTOM_REQUESTS("New custom requests"),
    OPEN_TICKETS("Open support tickets"),
    LOW_STOCK("Low stock variants")
}

data class AttentionItem(val kind: AttentionKind, val count: Int)

data class RevenueBar(val label: String, val value: Double)

data class BestSeller(
    val productId: String,
    val name: String,
    val imageUrl: String,
    val quantity: Int
)

data class LowStockItem(
    val productId: String,
    val productName: String,
    val color: String,
    val size: String,
    val stock: Int
)

data class DashboardStats(
    val kpis: DashboardKpis = DashboardKpis(),
    // Only rows with count > 0; empty = "All caught up"
    val attention: List<AttentionItem> = emptyList(),
    val revenueBars: List<RevenueBar> = emptyList(),
    val bestSellers: List<BestSeller> = emptyList(),
    val lowStock: List<LowStockItem> = emptyList(),
    val outForDelivery: Int = 0,
    val deliveredToday: Int = 0
)

data class DashboardUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val greeting: String = "",
    val dateLabel: String = "",
    val period: DashboardPeriod = DashboardPeriod.WEEK,
    val stats: DashboardStats = DashboardStats(),
    // Bar index the admin tapped; null = label the highest bar
    val selectedBar: Int? = null
)
