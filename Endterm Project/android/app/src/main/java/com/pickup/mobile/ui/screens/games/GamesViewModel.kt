package com.pickup.mobile.ui.screens.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pickup.mobile.data.repository.AuthRepository
import com.pickup.mobile.data.repository.GameRepository
import com.pickup.mobile.domain.model.AppError
import com.pickup.mobile.domain.model.Game
import com.pickup.mobile.domain.model.Sport
import com.pickup.mobile.ui.app.RefreshTracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GamesUiState(
    /** Null until the cache has been read for the first time. */
    val games: List<Game>? = null,
    val sport: Sport? = null,
    val search: String = "",
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val isOnline: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class GamesViewModel(
    private val games: GameRepository,
    authRepository: AuthRepository,
    private val isOnline: StateFlow<Boolean>,
) : ViewModel() {
    private val sport = MutableStateFlow<Sport?>(null)
    private val search = MutableStateFlow("")
    private val refresher = RefreshTracker(viewModelScope)

    /** The list on screen follows the filters immediately, from the local cache. */
    private val cachedGames: Flow<List<Game>> = combine(sport, search) { sport, search -> sport to search }
        .flatMapLatest { (sport, search) -> games.observeUpcoming(sport, search) }

    val uiState: StateFlow<GamesUiState> = combine(
        cachedGames,
        combine(sport, search) { sport, search -> sport to search },
        refresher.state,
        isOnline,
    ) { list, (sport, search), refresh, online ->
        GamesUiState(
            games = list,
            sport = sport,
            search = search,
            isRefreshing = refresh.isRefreshing,
            error = refresh.error,
            isOnline = online,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), GamesUiState())

    init {
        viewModelScope.launch {
            combine(
                sport,
                search.debounce(SEARCH_DEBOUNCE_MILLIS).map { it.trim() }.distinctUntilChanged(),
                authRepository.session.map { it?.userId }.distinctUntilChanged(),
                isOnline,
            ) { sport, search, _, online -> Triple(sport, search, online) }
                .collect { (sport, search, online) -> refresh(sport, search, online) }
        }
    }

    fun onSportChange(value: Sport?) {
        sport.value = value
    }

    fun onSearchChange(value: String) {
        search.value = value
    }

    fun refresh() {
        refresh(sport.value, search.value.trim(), isOnline.value)
    }

    private fun refresh(sport: Sport?, search: String, online: Boolean) {
        if (online) {
            refresher.refresh { games.refreshUpcoming(sport, search) }
        } else {
            refresher.skipOffline()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val SEARCH_DEBOUNCE_MILLIS = 400L
    }
}
