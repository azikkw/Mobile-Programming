package com.pickup.mobile.ui.screens.venues

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pickup.mobile.ui.app.appViewModelFactory
import com.pickup.mobile.ui.components.MessageState
import com.pickup.mobile.ui.components.RefreshableContent
import com.pickup.mobile.ui.components.ScreenScaffold
import com.pickup.mobile.ui.components.SearchField
import com.pickup.mobile.ui.components.VenueCard

@Composable
fun VenuesScreen(onOpenVenue: (Long) -> Unit, onAddVenue: () -> Unit) {
    val viewModel: VenuesViewModel = viewModel(
        factory = appViewModelFactory { VenuesViewModel(it.venueRepository, it.isOnline) },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ScreenScaffold(
        title = "Venues",
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddVenue,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add venue") },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SearchField(
                value = state.search,
                onValueChange = viewModel::onSearchChange,
                placeholder = "Search by name, address or district",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            val venues = state.venues
            RefreshableContent(
                isLoaded = venues != null,
                isEmpty = venues.isNullOrEmpty(),
                isRefreshing = state.isRefreshing,
                error = state.error,
                isOnline = state.isOnline,
                onRefresh = viewModel::refresh,
                empty = {
                    MessageState(
                        title = "No venues found",
                        message = if (state.search.isNotBlank()) "Try another search." else "Add the first place where people play.",
                    )
                },
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(venues.orEmpty(), key = { it.id }) { venue ->
                        VenueCard(venue = venue, onClick = { onOpenVenue(venue.id) })
                    }
                }
            }
        }
    }
}
