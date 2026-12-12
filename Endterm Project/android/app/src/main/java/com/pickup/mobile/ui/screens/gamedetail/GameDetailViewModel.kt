package com.pickup.mobile.ui.screens.gamedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pickup.mobile.data.repository.AuthRepository
import com.pickup.mobile.data.repository.GameRepository
import com.pickup.mobile.domain.model.AppError
import com.pickup.mobile.domain.model.Game
import com.pickup.mobile.domain.model.Outcome
import com.pickup.mobile.ui.app.ActionState
import com.pickup.mobile.ui.app.RefreshTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameDetailUiState(
    val isLoaded: Boolean = false,
    val game: Game? = null,
    val isSignedIn: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val isOnline: Boolean = true,
    val isActionRunning: Boolean = false,
    val message: String? = null,
)

class GameDetailViewModel(
    private val gameId: Long,
    private val games: GameRepository,
    authRepository: AuthRepository,
    private val isOnline: StateFlow<Boolean>,
) : ViewModel() {
    private val refresher = RefreshTracker(viewModelScope)
    private val action = MutableStateFlow(ActionState())
    private val signedIn = authRepository.session.map { it != null }.distinctUntilChanged()

    val uiState: StateFlow<GameDetailUiState> = combine(
        games.observeGame(gameId),
        signedIn,
        refresher.state,
        isOnline,
        action,
    ) { game, isSignedIn, refresh, online, action ->
        GameDetailUiState(
            isLoaded = true,
            game = game,
            isSignedIn = isSignedIn,
            isRefreshing = refresh.isRefreshing,
            error = refresh.error,
            isOnline = online,
            isActionRunning = action.isRunning,
            message = action.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), GameDetailUiState())

    init {
        viewModelScope.launch {
            authRepository.session.map { it?.userId }.distinctUntilChanged().collect { refresh() }
        }
    }

    fun refresh() {
        if (isOnline.value) {
            refresher.refresh { games.refreshGame(gameId) }
        } else {
            refresher.skipOffline()
        }
    }

    fun join() = runAction(successMessage = "You joined the game") { games.join(gameId) }

    fun leave() = runAction(successMessage = "You left the game") { games.leave(gameId) }

    fun onMessageShown() {
        action.update { it.copy(message = null) }
    }

    private fun runAction(successMessage: String, request: suspend () -> Outcome<Unit>) {
        if (action.value.isRunning) {
            return
        }
        viewModelScope.launch {
            action.value = ActionState(isRunning = true)
            val message = when (val result = request()) {
                is Outcome.Success -> successMessage
                is Outcome.Failure -> result.error.message
            }
            action.value = ActionState(isRunning = false, message = message)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
