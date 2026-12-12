package com.pickup.mobile.ui.screens.drafteditor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pickup.mobile.domain.model.GameLevel
import com.pickup.mobile.domain.model.Sport
import com.pickup.mobile.domain.model.Venue
import com.pickup.mobile.domain.validation.Validators
import com.pickup.mobile.ui.app.appViewModelFactory
import com.pickup.mobile.ui.components.ChoiceChips
import com.pickup.mobile.ui.components.FormError
import com.pickup.mobile.ui.components.FormTextField
import com.pickup.mobile.ui.components.LoadingState
import com.pickup.mobile.ui.components.MessageState
import com.pickup.mobile.ui.components.PickerField
import com.pickup.mobile.ui.components.PrimaryButton
import com.pickup.mobile.ui.components.ScreenScaffold
import com.pickup.mobile.ui.components.rememberNotificationPermissionGate
import com.pickup.mobile.ui.format.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun DraftEditorScreen(draftId: Long, onBack: () -> Unit, onDone: (message: String) -> Unit) {
    val viewModel: DraftEditorViewModel = viewModel(
        factory = appViewModelFactory {
            DraftEditorViewModel(draftId, it.draftRepository, it.venueRepository, it.isOnline)
        },
    )
    val form by viewModel.form.collectAsStateWithLifecycle()
    val venues by viewModel.venues.collectAsStateWithLifecycle()
    val withNotificationPermission = rememberNotificationPermissionGate()
    val currentOnDone by rememberUpdatedState(onDone)

    LaunchedEffect(form.doneMessage) {
        form.doneMessage?.let { currentOnDone(it) }
    }

    ScreenScaffold(
        title = if (draftId == DraftEditorViewModel.NEW_DRAFT) "New game" else "Edit draft",
        onBack = onBack,
    ) { padding ->
        when {
            !form.isLoaded -> LoadingState(Modifier.padding(padding))
            form.notFound -> MessageState(
                title = "Draft not found",
                message = "It may have been published or deleted.",
                modifier = Modifier.padding(padding),
            )
            else -> DraftForm(
                form = form,
                venues = venues,
                viewModel = viewModel,
                onPublish = { withNotificationPermission(viewModel::publish) },
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun DraftForm(
    form: DraftFormState,
    venues: List<Venue>,
    viewModel: DraftEditorViewModel,
    onPublish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showVenuePicker by rememberSaveable { mutableStateOf(false) }
    val enabled = !form.isSaving

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FormTextField(
            value = form.title,
            onValueChange = viewModel::onTitleChange,
            label = "Title",
            error = form.fieldErrors["title"],
            enabled = enabled,
        )
        ChoiceChips(
            title = "Sport",
            options = Sport.entries,
            selected = form.sport,
            optionLabel = { it.label },
            onSelect = { selected -> selected?.let(viewModel::onSportChange) },
            enabled = enabled,
        )
        ChoiceChips(
            title = "Level",
            options = GameLevel.entries,
            selected = form.level,
            optionLabel = { it.label },
            onSelect = { selected -> selected?.let(viewModel::onLevelChange) },
            enabled = enabled,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickerField(
                value = form.date?.let { Formatters.date(it) }.orEmpty(),
                label = "Date",
                onClick = { showDatePicker = true },
                error = form.fieldErrors["starts_at"],
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            PickerField(
                value = form.time?.let { Formatters.time(it) }.orEmpty(),
                label = "Time",
                onClick = { showTimePicker = true },
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
        }
        PickerField(
            value = form.venueName.orEmpty(),
            label = "Venue",
            onClick = { showVenuePicker = true },
            error = form.fieldErrors["venue_id"],
            enabled = enabled,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FormTextField(
                value = form.duration,
                onValueChange = viewModel::onDurationChange,
                label = "Minutes",
                error = form.fieldErrors["duration_minutes"],
                keyboardType = KeyboardType.Number,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            FormTextField(
                value = form.capacity,
                onValueChange = viewModel::onCapacityChange,
                label = "Players",
                error = form.fieldErrors["capacity"],
                keyboardType = KeyboardType.Number,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
        }
        FormTextField(
            value = form.price,
            onValueChange = viewModel::onPriceChange,
            label = "Price per player, ₸ (0 = free)",
            error = form.fieldErrors["price"],
            keyboardType = KeyboardType.Number,
            enabled = enabled,
        )
        FormTextField(
            value = form.description,
            onValueChange = viewModel::onDescriptionChange,
            label = "Description (optional)",
            error = form.fieldErrors["description"],
            hint = "${form.description.length} / ${Validators.GAME_DESCRIPTION_MAX}",
            singleLine = false,
            minLines = 3,
            imeAction = ImeAction.Default,
            enabled = enabled,
        )
        Text(
            "Publish works offline too: the game is sent as soon as there is a connection, " +
                "and a notification tells you the result.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FormError(form.error)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = viewModel::save, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("Save draft")
            }
            PrimaryButton(text = "Publish", onClick = onPublish, loading = form.isSaving, modifier = Modifier.weight(1f))
        }
    }

    if (showDatePicker) {
        GameDatePicker(
            initial = form.date,
            onPicked = viewModel::onDateChange,
            onDismiss = { showDatePicker = false },
        )
    }
    if (showTimePicker) {
        GameTimePicker(
            initial = form.time,
            onPicked = viewModel::onTimeChange,
            onDismiss = { showTimePicker = false },
        )
    }
    if (showVenuePicker) {
        VenuePicker(
            venues = venues,
            onPicked = viewModel::onVenueChange,
            onDismiss = { showVenuePicker = false },
        )
    }
}

/** Only today and later days can be picked. The picker works with UTC midnights. */
@OptIn(ExperimentalMaterial3Api::class)
private object TodayAndLater : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        utcTimeMillis >= LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    override fun isSelectableYear(year: Int): Boolean = year >= LocalDate.now().year
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameDatePicker(initial: LocalDate?, onPicked: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        selectableDates = TodayAndLater,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onPicked(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    onDismiss()
                },
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameTimePicker(initial: LocalTime?, onPicked: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(
        initialHour = initial?.hour ?: DEFAULT_HOUR,
        initialMinute = initial?.minute ?: 0,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start time") },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(
                onClick = {
                    onPicked(LocalTime.of(state.hour, state.minute))
                    onDismiss()
                },
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private const val DEFAULT_HOUR = 18

@Composable
private fun VenuePicker(venues: List<Venue>, onPicked: (Venue) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose a venue") },
        text = {
            if (venues.isEmpty()) {
                Text(
                    "No venues saved on this device yet. Open Venues while online to load them, " +
                        "or add a new venue there.",
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(venues, key = { it.id }) { venue ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPicked(venue)
                                    onDismiss()
                                }
                                .padding(vertical = 12.dp),
                        ) {
                            Text(venue.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${venue.address} · ${venue.district}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
