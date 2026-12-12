package com.pickup.mobile.ui.screens.drafteditor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pickup.mobile.data.repository.DraftRepository
import com.pickup.mobile.data.repository.VenueRepository
import com.pickup.mobile.domain.model.DraftInput
import com.pickup.mobile.domain.model.GameLevel
import com.pickup.mobile.domain.model.Sport
import com.pickup.mobile.domain.model.Venue
import com.pickup.mobile.domain.validation.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

/** The draft form. Numbers are kept as text while the user types them. */
data class DraftFormState(
    val isLoaded: Boolean = false,
    val notFound: Boolean = false,
    val title: String = "",
    val sport: Sport = Sport.FOOTBALL,
    val level: GameLevel = GameLevel.ANY,
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val duration: String = DEFAULT_DURATION,
    val capacity: String = DEFAULT_CAPACITY,
    val price: String = DEFAULT_PRICE,
    val description: String = "",
    val venueId: Long? = null,
    val venueName: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val error: String? = null,
    val isSaving: Boolean = false,
    /** Set when the draft was saved or queued: the screen closes and shows this message. */
    val doneMessage: String? = null,
) {
    fun toInput(): DraftInput = DraftInput(
        title = title,
        sport = sport,
        level = level,
        date = date,
        time = time,
        durationMinutes = duration.toIntOrNull(),
        capacity = capacity.toIntOrNull(),
        price = price.toIntOrNull(),
        description = description,
        venueId = venueId,
        venueName = venueName,
    )

    private companion object {
        const val DEFAULT_DURATION = "90"
        const val DEFAULT_CAPACITY = "10"
        const val DEFAULT_PRICE = "0"
    }
}

class DraftEditorViewModel(
    /** 0 for a new draft. */
    private val draftId: Long,
    private val drafts: DraftRepository,
    private val venueRepository: VenueRepository,
    private val isOnline: StateFlow<Boolean>,
) : ViewModel() {
    private val _form = MutableStateFlow(DraftFormState(isLoaded = draftId == NEW_DRAFT))
    val form: StateFlow<DraftFormState> = _form.asStateFlow()

    /** Venues for the picker come from the local cache, so a game can be organized offline. */
    val venues: StateFlow<List<Venue>> = venueRepository.observeVenues("")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    init {
        if (draftId != NEW_DRAFT) {
            viewModelScope.launch { load() }
        }
        if (isOnline.value) {
            viewModelScope.launch { venueRepository.refreshVenues("") }
        }
    }

    private suspend fun load() {
        val draft = drafts.getDraft(draftId)
        _form.value = if (draft == null) {
            DraftFormState(isLoaded = true, notFound = true)
        } else {
            DraftFormState(
                isLoaded = true,
                title = draft.title,
                sport = draft.sport,
                level = draft.level,
                date = draft.date,
                time = draft.time,
                duration = draft.durationMinutes?.toString().orEmpty(),
                capacity = draft.capacity?.toString().orEmpty(),
                price = draft.price?.toString().orEmpty(),
                description = draft.description,
                venueId = draft.venueId,
                venueName = draft.venueName,
                error = draft.errorMessage,
            )
        }
    }

    fun onTitleChange(value: String) = edit("title") { copy(title = value) }

    fun onSportChange(value: Sport) = edit("sport") { copy(sport = value) }

    fun onLevelChange(value: GameLevel) = edit("level") { copy(level = value) }

    fun onDateChange(value: LocalDate) = edit("starts_at") { copy(date = value) }

    fun onTimeChange(value: LocalTime) = edit("starts_at") { copy(time = value) }

    fun onDurationChange(value: String) = edit("duration_minutes") { copy(duration = digits(value)) }

    fun onCapacityChange(value: String) = edit("capacity") { copy(capacity = digits(value)) }

    fun onPriceChange(value: String) = edit("price") { copy(price = digits(value)) }

    fun onDescriptionChange(value: String) = edit("description") { copy(description = value) }

    fun onVenueChange(venue: Venue) = edit("venue_id") { copy(venueId = venue.id, venueName = venue.name) }

    /** Saves the draft on the device; needs only a title. */
    fun save() {
        val input = _form.value.toInput()
        submit(Validators.draftForSaving(input)) {
            drafts.save(draftId, input) ?: return@submit null
            "Draft saved"
        }
    }

    /** Saves the draft and hands it to the background job, which publishes it when the device is online. */
    fun publish() {
        val input = _form.value.toInput()
        submit(Validators.draftForPublishing(input)) {
            val localId = drafts.save(draftId, input) ?: return@submit null
            drafts.queueForPublishing(localId)
            if (isOnline.value) "Publishing your game…" else "Saved. The game will be published when you are back online."
        }
    }

    /** [action] returns the message to show, or null when nobody is signed in. */
    private fun submit(errors: Map<String, String>, action: suspend () -> String?) {
        if (_form.value.isSaving) {
            return
        }
        if (errors.isNotEmpty()) {
            _form.update { it.copy(fieldErrors = errors, error = "Check the highlighted fields") }
            return
        }
        viewModelScope.launch {
            _form.update { it.copy(isSaving = true, fieldErrors = emptyMap(), error = null) }
            val message = action()
            _form.update {
                if (message == null) {
                    it.copy(isSaving = false, error = "Sign in to save drafts")
                } else {
                    it.copy(isSaving = false, doneMessage = message)
                }
            }
        }
    }

    private fun edit(field: String, change: DraftFormState.() -> DraftFormState) {
        _form.update { it.change().copy(fieldErrors = it.fieldErrors - field) }
    }

    private fun digits(value: String): String = value.filter(Char::isDigit).take(MAX_DIGITS)

    companion object {
        const val NEW_DRAFT = 0L
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val MAX_DIGITS = 6
    }
}
