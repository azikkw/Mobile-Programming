package com.pickup.mobile.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
data object GamesRoute

@Serializable
data class GameDetailRoute(val gameId: Long)

@Serializable
data object VenuesRoute

@Serializable
data class VenueDetailRoute(val venueId: Long)

@Serializable
data object AddVenueRoute

@Serializable
data object DraftsRoute

/** [draftId] = 0 opens an empty form for a new game. */
@Serializable
data class DraftEditorRoute(val draftId: Long)

@Serializable
data object ProfileRoute

@Serializable
data object MyGamesRoute

@Serializable
data object SignInRoute

@Serializable
data object SignUpRoute

data class TopLevelDestination<T : Any>(
    val route: T,
    val label: String,
    val icon: ImageVector,
)

val TOP_LEVEL_DESTINATIONS: List<TopLevelDestination<out Any>> = listOf(
    TopLevelDestination(GamesRoute, "Games", Icons.Default.Home),
    TopLevelDestination(VenuesRoute, "Venues", Icons.Default.Place),
    TopLevelDestination(DraftsRoute, "Organize", Icons.Default.Create),
    TopLevelDestination(ProfileRoute, "Profile", Icons.Default.Person),
)
