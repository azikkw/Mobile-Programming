package com.pickup.mobile.ui.screens.venues

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pickup.mobile.data.repository.VenueRepository
import com.pickup.mobile.domain.model.AppError
import com.pickup.mobile.domain.model.Venue
import com.pickup.mobile.ui.app.RefreshTracker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

data class VenuesUiState(
    val venues: List<Venue>? = null,
    val search: String = "",
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
    val isOnline: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class VenuesViewModel(
    private val venues: VenueRepository,
    private val isOnline: StateFlow<Boolean>,
) : ViewModel() {
    private val search = MutableStateFlow("")
    private val refresher = RefreshTracker(viewModelScope)

    val uiState: StateFlow<VenuesUiState> = combine(
        search.flatMapLatest { venues.observeVenues(it) },
        search,
        refresher.state,
        isOnline,
    ) { list, search, refresh, online ->
        VenuesUiState(
            venues = list,
            search = search,
            isRefreshing = refresh.isRefreshing,
            error = refresh.error,
            isOnline = online,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), VenuesUiState())

    init {
        viewModelScope.launch {
            combine(
                search.debounce(SEARCH_DEBOUNCE_MILLIS.milliseconds).map { it.trim() }.distinctUntilChanged(),
                isOnline,
            ) { search, online -> search to online }
                .collect { (search, online) -> refresh(search, online) }
        }
    }

    fun onSearchChange(value: String) {
        search.value = value
    }

    fun refresh() {
        refresh(search.value.trim(), isOnline.value)
    }

    private fun refresh(search: String, online: Boolean) {
        if (online) {
            refresher.refresh { venues.refreshVenues(search) }
        } else {
            refresher.skipOffline()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val SEARCH_DEBOUNCE_MILLIS = 400L
    }
}
