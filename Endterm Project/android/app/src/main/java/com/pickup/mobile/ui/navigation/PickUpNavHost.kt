package com.pickup.mobile.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.pickup.mobile.ui.app.SessionState
import com.pickup.mobile.ui.components.LoadingState
import com.pickup.mobile.ui.components.ScreenScaffold
import com.pickup.mobile.ui.components.SignInRequired
import com.pickup.mobile.ui.screens.addvenue.AddVenueScreen
import com.pickup.mobile.ui.screens.auth.SignInScreen
import com.pickup.mobile.ui.screens.auth.SignUpScreen
import com.pickup.mobile.ui.screens.drafteditor.DraftEditorScreen
import com.pickup.mobile.ui.screens.drafteditor.DraftEditorViewModel
import com.pickup.mobile.ui.screens.drafts.DraftsScreen
import com.pickup.mobile.ui.screens.gamedetail.GameDetailScreen
import com.pickup.mobile.ui.screens.games.GamesScreen
import com.pickup.mobile.ui.screens.mygames.MyGamesScreen
import com.pickup.mobile.ui.screens.profile.ProfileScreen
import com.pickup.mobile.ui.screens.venuedetail.VenueDetailScreen
import com.pickup.mobile.ui.screens.venues.VenuesScreen

@Composable
fun PickUpNavHost(
    navController: NavHostController,
    sessionState: SessionState,
    showMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val back: () -> Unit = { navController.popBackStack() }
    val openSignIn: () -> Unit = { navController.navigate(SignInRoute) { launchSingleTop = true } }
    val openGame: (Long) -> Unit = { id -> navController.navigate(GameDetailRoute(id)) }
    val openVenue: (Long) -> Unit = { id -> navController.navigate(VenueDetailRoute(id)) }

    NavHost(navController = navController, startDestination = GamesRoute, modifier = modifier) {
        composable<GamesRoute> {
            GamesScreen(onOpenGame = openGame)
        }
        composable<GameDetailRoute> { entry ->
            GameDetailScreen(
                gameId = entry.toRoute<GameDetailRoute>().gameId,
                onBack = back,
                onOpenVenue = openVenue,
                onSignIn = openSignIn,
            )
        }
        composable<VenuesRoute> {
            VenuesScreen(
                onOpenVenue = openVenue,
                onAddVenue = { navController.navigate(AddVenueRoute) },
            )
        }
        composable<VenueDetailRoute> { entry ->
            VenueDetailScreen(
                venueId = entry.toRoute<VenueDetailRoute>().venueId,
                onBack = back,
                onOpenGame = openGame,
            )
        }
        composable<SignInRoute> {
            SignInScreen(
                onBack = back,
                onSignedIn = back,
                onSignUp = { navController.navigate(SignUpRoute) },
            )
        }
        composable<SignUpRoute> {
            SignUpScreen(
                onBack = back,
                onSignedUp = { navController.popBackStack<SignInRoute>(inclusive = true) },
            )
        }

        composable<DraftsRoute> {
            AuthGate(sessionState, "Organize a game", "Sign in to organize games. Drafts are kept on your device.", openSignIn) {
                DraftsScreen(
                    onNewDraft = { navController.navigate(DraftEditorRoute(DraftEditorViewModel.NEW_DRAFT)) },
                    onOpenDraft = { id -> navController.navigate(DraftEditorRoute(id)) },
                )
            }
        }
        composable<DraftEditorRoute> { entry ->
            AuthGate(sessionState, "New game", "Sign in to organize games.", openSignIn, onBack = back) {
                DraftEditorScreen(
                    draftId = entry.toRoute<DraftEditorRoute>().draftId,
                    onBack = back,
                    onDone = { message ->
                        showMessage(message)
                        navController.popBackStack()
                    },
                )
            }
        }
        composable<AddVenueRoute> {
            AuthGate(sessionState, "Add a venue", "Sign in to add venues.", openSignIn, onBack = back) {
                AddVenueScreen(
                    onBack = back,
                    onCreated = { id ->
                        showMessage("Venue added")
                        navController.navigate(VenueDetailRoute(id)) {
                            popUpTo<AddVenueRoute> { inclusive = true }
                        }
                    },
                )
            }
        }
        composable<ProfileRoute> {
            AuthGate(sessionState, "Profile", "Sign in to see your profile and your games.", openSignIn) {
                ProfileScreen(onOpenMyGames = { navController.navigate(MyGamesRoute) })
            }
        }
        composable<MyGamesRoute> {
            AuthGate(sessionState, "My games", "Sign in to see your games.", openSignIn, onBack = back) {
                MyGamesScreen(onBack = back, onOpenGame = openGame)
            }
        }
    }
}

/**
 * Protects screens of signed-in users: a guest (or a user whose session has just expired)
 * sees a "Sign in required" message instead of the screen.
 */
@Composable
private fun AuthGate(
    sessionState: SessionState,
    title: String,
    message: String,
    onSignIn: () -> Unit,
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    when (sessionState) {
        SessionState.Loading -> LoadingState()
        SessionState.Guest -> ScreenScaffold(title = title, onBack = onBack) { padding ->
            SignInRequired(message = message, onSignIn = onSignIn, modifier = Modifier.padding(padding))
        }
        is SessionState.SignedIn -> content()
    }
}
