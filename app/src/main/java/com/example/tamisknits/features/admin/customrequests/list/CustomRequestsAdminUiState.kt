package com.example.tamisknits.features.admin.customrequests.list

import com.example.tamisknits.models.ClientCustomizationRequest
import com.example.tamisknits.models.CustomizationStatuses

enum class CustomRequestTab(val label: String, val statuses: List<String>) {
    NEW("New", CustomizationStatuses.NEW),
    QUOTED("Quoted", CustomizationStatuses.QUOTED_GROUP),
    ACTIVE("Active", CustomizationStatuses.ACTIVE),
    CLOSED("Closed", CustomizationStatuses.CLOSED)
}

data class CustomRequestsAdminUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val selectedTab: CustomRequestTab = CustomRequestTab.NEW,
    val requests: List<ClientCustomizationRequest> = emptyList(),
    val clientNames: Map<String, String> = emptyMap()
) {
    val visibleRequests: List<ClientCustomizationRequest>
        get() = requests.filter { it.status in selectedTab.statuses }

    val pendingCount: Int
        get() = requests.count { it.status == CustomizationStatuses.PENDING }
}
