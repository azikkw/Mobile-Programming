package com.pickup.mobile.ui.screens.addvenue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pickup.mobile.data.repository.VenueRepository
import com.pickup.mobile.domain.model.Outcome
import com.pickup.mobile.domain.model.VenueInput
import com.pickup.mobile.domain.validation.Validators
import com.pickup.mobile.ui.app.FormUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AddVenueViewModel(private val venues: VenueRepository) : ViewModel() {
    private val _form = MutableStateFlow(FormUiState())
    val form: StateFlow<FormUiState> = _form.asStateFlow()

    private val _createdVenueId = MutableStateFlow<Long?>(null)
    val createdVenueId: StateFlow<Long?> = _createdVenueId.asStateFlow()

    fun submit(input: VenueInput) {
        if (_form.value.isSubmitting) {
            return
        }
        val errors = Validators.venue(input)
        if (errors.isNotEmpty()) {
            _form.update { it.invalid(errors) }
            return
        }
        viewModelScope.launch {
            _form.update { it.submitting() }
            when (val result = venues.createVenue(input)) {
                is Outcome.Success -> {
                    _createdVenueId.value = result.data.id
                    _form.update { it.done() }
                }
                is Outcome.Failure -> _form.update { it.failed(result.error) }
            }
        }
    }
}
