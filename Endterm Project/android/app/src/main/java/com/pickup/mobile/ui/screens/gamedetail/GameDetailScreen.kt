package com.pickup.mobile.ui.screens.gamedetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pickup.mobile.domain.model.Game
import com.pickup.mobile.domain.model.GameStatus
import com.pickup.mobile.ui.app.appViewModelFactory
import com.pickup.mobile.ui.components.ConfirmDialog
import com.pickup.mobile.ui.components.IconText
import com.pickup.mobile.ui.components.MessageState
import com.pickup.mobile.ui.components.ParticipationTag
import com.pickup.mobile.ui.components.PrimaryButton
import com.pickup.mobile.ui.components.RefreshableContent
import com.pickup.mobile.ui.components.ScreenScaffold
import com.pickup.mobile.ui.components.SnackbarMessageEffect
import com.pickup.mobile.ui.components.Tag
import com.pickup.mobile.ui.components.gameAvailability
import com.pickup.mobile.ui.format.Formatters

@Composable
fun GameDetailScreen(
    gameId: Long,
    onBack: () -> Unit,
    onOpenVenue: (Long) -> Unit,
    onSignIn: () -> Unit,
) {
    val viewModel: GameDetailViewModel = viewModel(
        factory = appViewModelFactory { GameDetailViewModel(gameId, it.gameRepository, it.authRepository, it.isOnline) },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SnackbarMessageEffect(state.message, viewModel::onMessageShown)

    ScreenScaffold(title = "Game", onBack = onBack) { padding ->
        RefreshableContent(
            isLoaded = state.isLoaded,
            isEmpty = state.game == null,
            isRefreshing = state.isRefreshing,
            error = state.error,
            isOnline = state.isOnline,
            onRefresh = viewModel::refresh,
            empty = { MessageState(title = "Game not available", message = "It may have been deleted.") },
            modifier = Modifier.padding(padding),
        ) {
            state.game?.let { game ->
                GameDetails(
                    game = game,
                    isSignedIn = state.isSignedIn,
                    isActionRunning = state.isActionRunning,
                    onJoin = viewModel::join,
                    onLeave = viewModel::leave,
                    onOpenVenue = { onOpenVenue(game.venue.id) },
                    onSignIn = onSignIn,
                )
            }
        }
    }
}

@Composable
private fun GameDetails(
    game: Game,
    isSignedIn: Boolean,
    isActionRunning: Boolean,
    onJoin: () -> Unit,
    onLeave: () -> Unit,
    onOpenVenue: () -> Unit,
    onSignIn: () -> Unit,
) {
    var confirmLeave by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Tag(game.sport.label)
            Tag(game.level.label)
            ParticipationTag(game)
        }
        Text(game.title, style = MaterialTheme.typography.headlineSmall)

        IconText(Icons.Default.DateRange, "${Formatters.gameTime(game.startsAt)} · ${Formatters.duration(game.durationMinutes)}")
        IconText(
            Icons.Default.Place,
            "${game.venue.name}, ${game.venue.address} · ${game.venue.district}",
            modifier = Modifier.clickable(onClick = onOpenVenue),
        )
        IconText(Icons.Default.Person, "Organizer: ${game.organizerName}")
        IconText(Icons.Default.Face, "Players: ${game.playersCount} of ${game.capacity}")
        IconText(Icons.Default.Star, "Price: ${Formatters.price(game.price)}")
        Text(
            gameAvailability(game),
            style = MaterialTheme.typography.titleSmall,
            color = if (game.isJoinable || game.isJoined || game.isOrganizer) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            },
        )

        if (!game.description.isNullOrBlank()) {
            HorizontalDivider()
            Text(game.description, style = MaterialTheme.typography.bodyLarge)
        }
        HorizontalDivider()

        when {
            !isSignedIn -> {
                Text("Guests can browse games. Sign in to take a spot.", style = MaterialTheme.typography.bodyMedium)
                PrimaryButton(text = "Sign in to join", onClick = onSignIn)
            }
            game.isOrganizer -> Text(
                "You organize this game. It is listed in Profile → My games.",
                style = MaterialTheme.typography.bodyMedium,
            )
            game.isJoined -> OutlinedButton(
                onClick = { confirmLeave = true },
                enabled = !isActionRunning && !game.hasStarted,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (game.hasStarted) "The game has started" else "Leave game")
            }
            game.isJoinable -> PrimaryButton(text = "Join game", onClick = onJoin, loading = isActionRunning)
            else -> Text(cannotJoinReason(game), style = MaterialTheme.typography.bodyMedium)
        }
    }

    if (confirmLeave) {
        ConfirmDialog(
            title = "Leave the game?",
            text = "Your spot will be free for other players.",
            confirmLabel = "Leave",
            onConfirm = onLeave,
            onDismiss = { confirmLeave = false },
        )
    }
}

private fun cannotJoinReason(game: Game): String = when {
    game.status == GameStatus.CANCELLED -> "This game is cancelled."
    game.hasStarted -> "This game has already started."
    game.status == GameStatus.CLOSED -> "The organizer has closed registration."
    else -> "No spots left in this game."
}
