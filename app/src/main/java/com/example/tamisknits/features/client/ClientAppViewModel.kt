package com.example.tamisknits.features.client

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tamisknits.features.client.common.ClientCartUseCase
import com.example.tamisknits.features.client.common.ClientUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ClientAppViewModel @Inject constructor(
    cartUseCase: ClientCartUseCase,
    userUseCase: ClientUserUseCase
) : ViewModel() {

    // Guests are simply signed out. Signing in always opens a fresh ClientApp (new back stack
    // entry, new ViewModels), so reading it once here is enough.
    val isGuest: Boolean = userUseCase.isSignedOut

    // getCartCount emits 0 without a listener when there's no uid.
    val cartCount: StateFlow<Int> = cartUseCase.getCartCount(userUseCase.currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
}
