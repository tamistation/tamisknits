package com.example.tamisknits.features.admin.orders

import com.example.tamisknits.models.Orders


data class OrderManagementUiState(
    val isLoading: Boolean = true,
    val allOrders: List<Orders> = emptyList(),
    val calculatedTotals: Map<String, Double> = emptyMap(),
    val selectedTab: OrderTab = OrderTab.PENDING,
    val searchQuery: String = "",
    val selectedFilter: OrderFilter = OrderFilter.ALL,
    val cancelDialogOrderId: String? = null,
    val cancelReason: String = "",
    val draggingOrderId: String? = null,
    // Shown in a dialog when an order can't be confirmed for lack of stock.
    val stockError: String? = null,
    val stockErrorOrderId: String? = null,
    // Other status-change failures, shown in the snackbar.
    val message: String? = null
)

//val are readonly values
//the selected filter can only be of value of the orderfilter
//default one is set to All
//same thing for selected tabs

