package com.pickup.mobile.ui.app

import com.pickup.mobile.domain.model.AppError
import com.pickup.mobile.domain.model.Outcome
import com.pickup.mobile.domain.model.errorOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RefreshState(
    val isRefreshing: Boolean = false,
    val error: AppError? = null,
)

class RefreshTracker(private val scope: CoroutineScope) {

    // Every screen starts loading as soon as its ViewModel is created, so "refreshing" is the first state:
    // the screen shows a spinner instead of flashing "nothing here" before the request starts.
    private val _state = MutableStateFlow(RefreshState(isRefreshing = true))
    val state: StateFlow<RefreshState> = _state.asStateFlow()

    private var job: Job? = null

    fun refresh(request: suspend () -> Outcome<*>) {
        job?.cancel()
        _state.update { it.copy(isRefreshing = true) }
        job = scope.launch {
            val result = request()
            ensureActive()
            _state.value = RefreshState(isRefreshing = false, error = result.errorOrNull)
        }
    }

    /** Offline: no request is sent, the cached data is shown with the reason. */
    fun skipOffline() {
        job?.cancel()
        _state.value = RefreshState(isRefreshing = false, error = AppError.Network)
    }
}
