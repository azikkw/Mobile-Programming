package com.pickup.mobile.ui.screens.mygames

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pickup.mobile.domain.model.MyGamesRole
import com.pickup.mobile.ui.app.appViewModelFactory
import com.pickup.mobile.ui.components.GameCard
import com.pickup.mobile.ui.components.MessageState
import com.pickup.mobile.ui.components.RefreshableContent
import com.pickup.mobile.ui.components.ScreenScaffold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyGamesScreen(onBack: () -> Unit, onOpenGame: (Long) -> Unit) {
    val viewModel: MyGamesViewModel = viewModel(
        factory = appViewModelFactory { MyGamesViewModel(it.gameRepository, it.isOnline) },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ScreenScaffold(title = "My games", onBack = onBack) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = state.role.ordinal) {
                MyGamesRole.entries.forEach { role ->
                    Tab(
                        selected = role == state.role,
                        onClick = { viewModel.onRoleChange(role) },
                        text = { Text(role.label) },
                    )
                }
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
                        title = "Nothing planned",
                        message = when (state.role) {
                            MyGamesRole.PLAYER -> "Games you join will appear here."
                            MyGamesRole.ORGANIZER -> "Games you publish from Organize will appear here."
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
