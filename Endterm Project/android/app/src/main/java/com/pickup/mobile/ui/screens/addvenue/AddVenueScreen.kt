package com.pickup.mobile.ui.screens.addvenue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pickup.mobile.domain.model.Surface
import com.pickup.mobile.domain.model.VenueInput
import com.pickup.mobile.domain.validation.Validators
import com.pickup.mobile.ui.app.FormUiState
import com.pickup.mobile.ui.app.appViewModelFactory
import com.pickup.mobile.ui.components.ChoiceChips
import com.pickup.mobile.ui.components.FormError
import com.pickup.mobile.ui.components.FormTextField
import com.pickup.mobile.ui.components.PrimaryButton
import com.pickup.mobile.ui.components.ScreenScaffold

@Composable
fun AddVenueScreen(onBack: () -> Unit, onCreated: (Long) -> Unit) {
    val viewModel: AddVenueViewModel = viewModel(factory = appViewModelFactory { AddVenueViewModel(it.venueRepository) })
    val form by viewModel.form.collectAsStateWithLifecycle()
    val createdVenueId by viewModel.createdVenueId.collectAsStateWithLifecycle()
    val currentOnCreated by rememberUpdatedState(onCreated)

    LaunchedEffect(createdVenueId) {
        createdVenueId?.let { currentOnCreated(it) }
    }

    ScreenScaffold(title = "Add a venue", onBack = onBack) { padding ->
        VenueForm(form = form, onSubmit = viewModel::submit, modifier = Modifier.padding(padding))
    }
}

@Composable
private fun VenueForm(form: FormUiState, onSubmit: (VenueInput) -> Unit, modifier: Modifier = Modifier) {
    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var district by rememberSaveable { mutableStateOf("") }
    var surface by rememberSaveable { mutableStateOf(Surface.ARTIFICIAL) }
    var description by rememberSaveable { mutableStateOf("") }
    val enabled = !form.isSubmitting

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FormTextField(name, { name = it }, "Name", error = form.fieldErrors["name"], enabled = enabled)
        FormTextField(address, { address = it }, "Address", error = form.fieldErrors["address"], enabled = enabled)
        FormTextField(district, { district = it }, "District", error = form.fieldErrors["district"], enabled = enabled)
        ChoiceChips(
            title = "Surface",
            options = Surface.entries,
            selected = surface,
            optionLabel = { it.label },
            onSelect = { selected -> selected?.let { surface = it } },
            enabled = enabled,
        )
        FormTextField(
            description,
            { description = it },
            "Description (optional)",
            error = form.fieldErrors["description"],
            hint = "${description.length} / ${Validators.VENUE_DESCRIPTION_MAX}",
            enabled = enabled,
            singleLine = false,
            minLines = 3,
            imeAction = ImeAction.Default,
        )
        FormError(form.error)
        PrimaryButton(
            text = "Add venue",
            loading = form.isSubmitting,
            onClick = { onSubmit(VenueInput(name, address, district, surface, description)) },
        )
    }
}
