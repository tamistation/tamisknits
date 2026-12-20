package com.example.tamisknits.features.delivery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tamisknits.features.authentication.session.AccountStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// Root of the driver app; only watches for the account being blocked (see AccountStatusUseCase).
@HiltViewModel
class DeliveryAppViewModel @Inject constructor(
    private val accountStatusUseCase: AccountStatusUseCase
) : ViewModel() {

    private val _accountBlocked = MutableStateFlow(false)
    val accountBlocked: StateFlow<Boolean> = _accountBlocked.asStateFlow()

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
