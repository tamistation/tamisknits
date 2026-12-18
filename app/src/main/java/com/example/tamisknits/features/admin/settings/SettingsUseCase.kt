package com.example.tamisknits.features.admin.settings

import com.example.tamisknits.models.CustomizationStatuses
import com.example.tamisknits.repository.SupportRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SettingsUseCase @Inject constructor(
    private val supportRepository: SupportRepository
) {
    fun pendingCustomRequestsCount(): Flow<Int> =
        supportRepository.getCustomizationRequests().map { result ->
            result.getOrNull().orEmpty().count { it.status == CustomizationStatuses.PENDING }
        }
}
