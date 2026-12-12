package com.pickup.mobile.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pickup.mobile.data.repository.AuthRepository
import com.pickup.mobile.domain.model.AppError
import com.pickup.mobile.domain.model.User
import com.pickup.mobile.ui.app.RefreshTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoaded: Boolean = false,
    val user: User? = null,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val isOnline: Boolean = true,
    val isSigningOut: Boolean = false,
)

class ProfileViewModel(
    private val auth: AuthRepository,
    private val isOnline: StateFlow<Boolean>,
) : ViewModel() {
    private val refresher = RefreshTracker(viewModelScope)
    private val signingOut = MutableStateFlow(false)

    val uiState: StateFlow<ProfileUiState> = combine(
        auth.profile,
        refresher.state,
        isOnline,
        signingOut,
    ) { user, refresh, online, isSigningOut ->
        ProfileUiState(
            isLoaded = true,
            user = user,
            isRefreshing = refresh.isRefreshing,
            error = refresh.error,
            isOnline = online,
            isSigningOut = isSigningOut,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ProfileUiState())

    init {
        viewModelScope.launch {
            auth.session.map { it?.userId }.distinctUntilChanged().filterNotNull().collect { refresh() }
        }
    }

    fun refresh() {
        if (isOnline.value) {
            refresher.refresh { auth.refreshProfile() }
        } else {
            refresher.skipOffline()
        }
    }

    fun signOut() {
        if (signingOut.value) {
            return
        }
        viewModelScope.launch {
            signingOut.value = true
            auth.signOut()
            signingOut.value = false
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
