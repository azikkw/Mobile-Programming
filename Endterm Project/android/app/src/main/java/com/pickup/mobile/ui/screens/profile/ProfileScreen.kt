package com.pickup.mobile.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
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
import com.pickup.mobile.domain.model.User
import com.pickup.mobile.ui.app.appViewModelFactory
import com.pickup.mobile.ui.components.ConfirmDialog
import com.pickup.mobile.ui.components.IconText
import com.pickup.mobile.ui.components.MessageState
import com.pickup.mobile.ui.components.PrimaryButton
import com.pickup.mobile.ui.components.RefreshableContent
import com.pickup.mobile.ui.components.ScreenScaffold
import com.pickup.mobile.ui.format.Formatters

@Composable
fun ProfileScreen(onOpenMyGames: () -> Unit) {
    val viewModel: ProfileViewModel = viewModel(
        factory = appViewModelFactory { ProfileViewModel(it.authRepository, it.isOnline) },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }

    ScreenScaffold(title = "Profile") { padding ->
        RefreshableContent(
            isLoaded = state.isLoaded,
            isEmpty = state.user == null,
            isRefreshing = state.isRefreshing,
            error = state.error,
            isOnline = state.isOnline,
            onRefresh = viewModel::refresh,
            empty = { MessageState(title = "No profile", message = "Pull down to load your profile.") },
            modifier = Modifier.padding(padding),
        ) {
            state.user?.let { user ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ProfileHeader(user)
                    HorizontalDivider()
                    IconText(Icons.Default.Email, user.email)
                    IconText(Icons.Default.Star, "Level: ${user.skillLevel.label}")
                    IconText(Icons.Default.DateRange, "Member since ${Formatters.date(user.createdAt)}")
                    if (!user.bio.isNullOrBlank()) {
                        Text(user.bio, style = MaterialTheme.typography.bodyLarge)
                    }
                    HorizontalDivider()
                    PrimaryButton(text = "My games", onClick = onOpenMyGames)
                    OutlinedButton(
                        onClick = { confirmSignOut = true },
                        enabled = !state.isSigningOut,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (state.isSigningOut) "Signing out…" else "Sign out")
                    }
                }
            }
        }
    }

    if (confirmSignOut) {
        ConfirmDialog(
            title = "Sign out?",
            text = "Your drafts stay on this device and come back when you sign in again.",
            confirmLabel = "Sign out",
            onConfirm = viewModel::signOut,
            onDismiss = { confirmSignOut = false },
        )
    }
}

@Composable
private fun ProfileHeader(user: User) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                user.fullName.firstOrNull()?.uppercase().orEmpty(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Text(user.fullName, style = MaterialTheme.typography.headlineSmall)
    }
}
