package com.pickup.mobile.ui.screens.venuedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pickup.mobile.data.repository.VenueRepository
import com.pickup.mobile.domain.model.AppError
import com.pickup.mobile.domain.model.VenueDetails
import com.pickup.mobile.ui.app.RefreshTracker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class VenueDetailUiState(
    val isLoaded: Boolean = false,
    val details: VenueDetails? = null,
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val isOnline: Boolean = true,
)

class VenueDetailViewModel(
    private val venueId: Long,
    private val venues: VenueRepository,
    private val isOnline: StateFlow<Boolean>,
) : ViewModel() {
    private val refresher = RefreshTracker(viewModelScope)

    val uiState: StateFlow<VenueDetailUiState> = combine(
        venues.observeDetails(venueId),
        refresher.state,
        isOnline,
    ) { details, refresh, online ->
        VenueDetailUiState(
            isLoaded = true,
            details = details,
            isRefreshing = refresh.isRefreshing,
            error = refresh.error,
            isOnline = online,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), VenueDetailUiState())

    init {
        refresh()
    }

    fun refresh() {
        if (isOnline.value) {
            refresher.refresh { venues.refreshDetails(venueId) }
        } else {
            refresher.skipOffline()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
