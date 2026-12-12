package com.pickup.mobile.ui.screens.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pickup.mobile.domain.model.Sport
import com.pickup.mobile.ui.app.appViewModelFactory
import com.pickup.mobile.ui.components.ChoiceChips
import com.pickup.mobile.ui.components.GameCard
import com.pickup.mobile.ui.components.MessageState
import com.pickup.mobile.ui.components.RefreshableContent
import com.pickup.mobile.ui.components.ScreenScaffold
import com.pickup.mobile.ui.components.SearchField

@Composable
fun GamesScreen(onOpenGame: (Long) -> Unit) {
    val viewModel: GamesViewModel = viewModel(
        factory = appViewModelFactory { GamesViewModel(it.gameRepository, it.authRepository, it.isOnline) },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ScreenScaffold(title = "Upcoming games") { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchField(
                    value = state.search,
                    onValueChange = viewModel::onSearchChange,
                    placeholder = "Search by title, venue or district",
                )
                ChoiceChips(
                    options = Sport.entries,
                    selected = state.sport,
                    optionLabel = { it.label },
                    onSelect = viewModel::onSportChange,
                    allLabel = "All sports",
                )
            }
            val games = state.games
            RefreshableContent(
                isLoaded = games != null,
                isEmpty = games.isNullOrEmpty(),
                isRefreshing = state.isRefreshing,
                error = state.error,
                isOnline = state.isOnline,
                onRefresh = viewModel::refresh,
                empty = {
                    MessageState(
                        title = "No games found",
                        message = if (state.sport != null || state.search.isNotBlank()) {
                            "Try another sport or search."
                        } else {
                            "Nobody has organized a game yet. Be the first: open Organize."
                        },
                    )
                },
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(games.orEmpty(), key = { it.id }) { game ->
                        GameCard(game = game, onClick = { onOpenGame(game.id) })
                    }
                }
            }
        }
    }
}
