package com.pickup.mobile.ui.screens.mygames

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pickup.mobile.data.repository.GameRepository
import com.pickup.mobile.domain.model.AppError
import com.pickup.mobile.domain.model.Game
import com.pickup.mobile.domain.model.MyGamesRole
import com.pickup.mobile.ui.app.RefreshTracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MyGamesUiState(
    val role: MyGamesRole = MyGamesRole.PLAYER,
    val games: List<Game>? = null,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val isOnline: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MyGamesViewModel(
    private val games: GameRepository,
    private val isOnline: StateFlow<Boolean>,
) : ViewModel() {
    private val role = MutableStateFlow(MyGamesRole.PLAYER)
    private val refresher = RefreshTracker(viewModelScope)

    val uiState: StateFlow<MyGamesUiState> = combine(
        role,
        role.flatMapLatest { games.observeMyGames(it) },
        refresher.state,
        isOnline,
    ) { role, list, refresh, online ->
        MyGamesUiState(
            role = role,
            games = list,
            isRefreshing = refresh.isRefreshing,
            error = refresh.error,
            isOnline = online,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), MyGamesUiState())

    init {
        viewModelScope.launch {
            combine(role, isOnline) { role, online -> role to online }
                .collect { (role, online) -> refresh(role, online) }
        }
    }

    fun onRoleChange(value: MyGamesRole) {
        role.value = value
    }

    fun refresh() {
        refresh(role.value, isOnline.value)
    }

    private fun refresh(role: MyGamesRole, online: Boolean) {
        if (online) {
            refresher.refresh { games.refreshMyGames(role) }
        } else {
            refresher.skipOffline()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
