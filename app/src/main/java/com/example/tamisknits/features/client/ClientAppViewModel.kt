package com.example.tamisknits.features.client

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tamisknits.features.authentication.session.AccountStatusUseCase
import com.example.tamisknits.features.client.common.ClientCartUseCase
import com.example.tamisknits.features.client.common.ClientUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ClientAppViewModel @Inject constructor(
    cartUseCase: ClientCartUseCase,
    userUseCase: ClientUserUseCase,
    private val accountStatusUseCase: AccountStatusUseCase
) : ViewModel() {

    // Guests are simply signed out. Signing in always opens a fresh ClientApp (new back stack
    // entry, new ViewModels), so reading it once here is enough.
    val isGuest: Boolean = userUseCase.isSignedOut

    // getCartCount emits 0 without a listener when there's no uid.
    val cartCount: StateFlow<Int> = cartUseCase.getCartCount(userUseCase.currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // True once the admin blocks this account; ClientApp then goes to the login screen.
    private val _accountBlocked = MutableStateFlow(false)
    val accountBlocked: StateFlow<Boolean> = _accountBlocked.asStateFlow()

    // Own-profile listener for signed-in clients (none for guests).
    private val blockedWatch: Job = viewModelScope.launch {
        accountStatusUseCase.blockedEvents().collect {
            accountStatusUseCase.signOut()
            _accountBlocked.value = true
        }
    }

    override fun onCleared() {
        blockedWatch.cancel() // removes the profile listener
        super.onCleared()
    }
}
