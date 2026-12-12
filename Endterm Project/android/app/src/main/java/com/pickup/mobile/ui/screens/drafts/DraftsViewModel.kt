package com.pickup.mobile.ui.screens.drafts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pickup.mobile.data.repository.DraftRepository
import com.pickup.mobile.domain.model.GameDraft
import com.pickup.mobile.domain.validation.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DraftsUiState(
    /** Null until the database has been read. */
    val drafts: List<GameDraft>? = null,
    val isOnline: Boolean = true,
    val message: String? = null,
)

class DraftsViewModel(
    private val drafts: DraftRepository,
    private val isOnline: StateFlow<Boolean>,
) : ViewModel() {

    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<DraftsUiState> = combine(drafts.observeDrafts(), isOnline, message) { list, online, message ->
        DraftsUiState(drafts = list, isOnline = online, message = message)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), DraftsUiState())

    fun publish(draft: GameDraft) {
        val errors = Validators.draftForPublishing(draft.toInput())
        if (errors.isNotEmpty()) {
            message.value = "Open the draft and complete it first: ${errors.values.first()}"
            return
        }
        viewModelScope.launch {
            drafts.queueForPublishing(draft.localId)
            message.value = if (isOnline.value) {
                "Publishing \"${draft.title}\"…"
            } else {
                "\"${draft.title}\" will be published when you are back online"
            }
        }
    }

    fun delete(draft: GameDraft) {
        viewModelScope.launch {
            drafts.delete(draft.localId)
            message.value = "Draft deleted"
        }
    }

    fun onMessageShown() {
        message.value = null
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
