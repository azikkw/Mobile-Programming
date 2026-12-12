package com.pickup.mobile.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pickup.mobile.data.repository.AuthRepository
import com.pickup.mobile.domain.model.Session
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface SessionState {
    data object Loading : SessionState

    data object Guest : SessionState

    data class SignedIn(val session: Session) : SessionState
}

class AppViewModel(authRepository: AuthRepository) : ViewModel() {

    val sessionState: StateFlow<SessionState> = authRepository.session
        .map { session -> if (session == null) SessionState.Guest else SessionState.SignedIn(session) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)

    val sessionExpired: SharedFlow<Unit> = authRepository.sessionExpired
}
