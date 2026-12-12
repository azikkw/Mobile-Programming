package com.pickup.mobile.ui.screens.drafts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pickup.mobile.domain.model.DraftStatus
import com.pickup.mobile.domain.model.GameDraft
import com.pickup.mobile.ui.app.appViewModelFactory
import com.pickup.mobile.ui.components.Banner
import com.pickup.mobile.ui.components.ConfirmDialog
import com.pickup.mobile.ui.components.IconText
import com.pickup.mobile.ui.components.LoadingState
import com.pickup.mobile.ui.components.MessageState
import com.pickup.mobile.ui.components.ScreenScaffold
import com.pickup.mobile.ui.components.SnackbarMessageEffect
import com.pickup.mobile.ui.components.Tag
import com.pickup.mobile.ui.components.rememberNotificationPermissionGate
import com.pickup.mobile.ui.format.Formatters

@Composable
fun DraftsScreen(onNewDraft: () -> Unit, onOpenDraft: (Long) -> Unit) {
    val viewModel: DraftsViewModel = viewModel(
        factory = appViewModelFactory { DraftsViewModel(it.draftRepository, it.isOnline) },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val withNotificationPermission = rememberNotificationPermissionGate()
    // Id of the draft waiting for delete confirmation; saved so the dialog survives rotation.
    var draftToDelete by rememberSaveable { mutableStateOf<Long?>(null) }

    SnackbarMessageEffect(state.message, viewModel::onMessageShown)

    ScreenScaffold(
        title = "Organize a game",
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewDraft,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New game") },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (!state.isOnline) {
                Banner("You are offline. Drafts are saved on this device and published when you are back online.")
            }
            val drafts = state.drafts
            when {
                drafts == null -> LoadingState()
                drafts.isEmpty() -> MessageState(
                    title = "No drafts",
                    message = "Tap New game to organize one. It works offline too: the game is published " +
                        "as soon as you are back online.",
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(drafts, key = { it.localId }) { draft ->
                        DraftCard(
                            draft = draft,
                            onOpen = { onOpenDraft(draft.localId) },
                            onPublish = { withNotificationPermission { viewModel.publish(draft) } },
                            onDelete = { draftToDelete = draft.localId },
                        )
                    }
                }
            }
        }
    }

    val pendingDelete = draftToDelete?.let { id -> state.drafts?.firstOrNull { it.localId == id } }
    if (pendingDelete != null) {
        ConfirmDialog(
            title = "Delete the draft?",
            text = "\"${pendingDelete.title}\" will be removed from this device.",
            confirmLabel = "Delete",
            onConfirm = { viewModel.delete(pendingDelete) },
            onDismiss = { draftToDelete = null },
        )
    }
}

@Composable
private fun DraftCard(draft: GameDraft, onOpen: () -> Unit, onPublish: () -> Unit, onDelete: () -> Unit) {
    ElevatedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tag(draft.sport.label)
                DraftStatusTag(draft.status)
            }
            Text(draft.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            IconText(
                Icons.Default.DateRange,
                if (draft.date != null && draft.time != null) {
                    "${Formatters.date(draft.date)} · ${Formatters.time(draft.time)}"
                } else {
                    "Date and time not set"
                },
            )
            IconText(Icons.Default.Place, draft.venueName ?: "Venue not chosen")
            if (draft.status == DraftStatus.FAILED && draft.errorMessage != null) {
                Text(draft.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Edited ${Formatters.gameTime(draft.updatedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDelete) { Text("Delete") }
                if (draft.status != DraftStatus.QUEUED) {
                    TextButton(onClick = onPublish) { Text("Publish") }
                }
            }
        }
    }
}

@Composable
private fun DraftStatusTag(status: DraftStatus) {
    when (status) {
        DraftStatus.DRAFT -> Tag("Draft")
        DraftStatus.QUEUED -> Tag(
            "Publishing…",
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        DraftStatus.FAILED -> Tag(
            "Not published",
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}
