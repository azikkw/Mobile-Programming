package com.pickup.mobile.ui.screens.venuedetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pickup.mobile.domain.model.Venue
import com.pickup.mobile.ui.app.appViewModelFactory
import com.pickup.mobile.ui.components.GameCard
import com.pickup.mobile.ui.components.IconText
import com.pickup.mobile.ui.components.MessageState
import com.pickup.mobile.ui.components.RefreshableContent
import com.pickup.mobile.ui.components.ScreenScaffold
import com.pickup.mobile.ui.components.Tag

@Composable
fun VenueDetailScreen(venueId: Long, onBack: () -> Unit, onOpenGame: (Long) -> Unit) {
    val viewModel: VenueDetailViewModel = viewModel(
        factory = appViewModelFactory { VenueDetailViewModel(venueId, it.venueRepository, it.isOnline) },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val details = state.details

    ScreenScaffold(title = details?.venue?.name ?: "Venue", onBack = onBack) { padding ->
        RefreshableContent(
            isLoaded = state.isLoaded,
            isEmpty = details == null,
            isRefreshing = state.isRefreshing,
            error = state.error,
            isOnline = state.isOnline,
            onRefresh = viewModel::refresh,
            empty = { MessageState(title = "Venue not available", message = "It may have been deleted.") },
            modifier = Modifier.padding(padding),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (details != null) {
                    item { VenueHeader(details.venue) }
                    item {
                        Text(
                            "Upcoming games",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    if (details.upcomingGames.isEmpty()) {
                        item {
                            Text(
                                "No upcoming games here yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(details.upcomingGames, key = { it.id }) { game ->
                        GameCard(game = game, onClick = { onOpenGame(game.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun VenueHeader(venue: Venue) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(venue.name, style = MaterialTheme.typography.headlineSmall)
        Tag(venue.surface.label)
        IconText(Icons.Default.Place, "${venue.address} · ${venue.district}")
        if (!venue.description.isNullOrBlank()) {
            Text(venue.description, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
