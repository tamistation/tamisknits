package com.example.tamisknits.features.authentication.session

import com.example.tamisknits.models.UserStatuses
import com.example.tamisknits.models.dataOrNull
import com.example.tamisknits.repository.ClientAccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import javax.inject.Inject

// Kicks out a client or driver whose account the admin blocks while they're signed in.
// Reuses the own-profile listener (ClientAccountRepository.getProfile) instead of a new one;
// the listener is removed when the collecting scope ends (logout / app ViewModel cleared).
class AccountStatusUseCase @Inject constructor(
    private val accountRepository: ClientAccountRepository
) {
    // Emits once, when the signed-in user's status becomes blocked. Nothing for guests.
    fun blockedEvents(): Flow<Unit> {
        val uid = accountRepository.currentUid.orEmpty()
        if (uid.isBlank()) return emptyFlow()
        return accountRepository.getProfile(uid)
            .map { result -> UserStatuses.isBlocked(result.dataOrNull?.status) }
            .distinctUntilChanged()
            .filter { it }
            .take(1)
            .map { }
    }

    fun signOut() = accountRepository.signOut()
}
