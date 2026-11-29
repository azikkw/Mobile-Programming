package com.example.taskflow.ui.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.taskflow.domain.TaskValidator
import com.example.taskflow.model.Priority
import com.example.taskflow.ui.AppViewModelProvider
import com.example.taskflow.ui.components.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskFormScreen(
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    viewModel: TaskFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onNavigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEditing) "Edit task" else "New task") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            state.notFound -> EmptyState(
                title = "Task not found",
                message = "It may have been deleted",
                modifier = Modifier.padding(innerPadding)
            )

            else -> TaskFormContent(
                state = state,
                onTitleChange = viewModel::onTitleChange,
                onHoursChange = viewModel::onHoursChange,
                onTagsChange = viewModel::onTagsChange,
                onPriorityChange = viewModel::onPriorityChange,
                onSave = viewModel::save,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
fun TaskFormContent(
    state: TaskFormUiState,
    onTitleChange: (String) -> Unit,
    onHoursChange: (String) -> Unit,
    onTagsChange: (String) -> Unit,
    onPriorityChange: (Priority) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val titleError = state.errors.title.takeIf { state.showErrors }
    val hoursError = state.errors.hours.takeIf { state.showErrors }
    val tagsError = state.errors.tags.takeIf { state.showErrors }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = state.title,
            onValueChange = onTitleChange,
            label = { Text("Title *") },
            isError = titleError != null,
            supportingText = {
                Text(titleError ?: "${state.title.trim().length}/${TaskValidator.TITLE_MAX_LENGTH}")
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.hours,
            onValueChange = onHoursChange,
            label = { Text("Estimate (hours) *") },
            isError = hoursError != null,
            supportingText = {
                Text(hoursError ?: "From ${TaskValidator.HOURS_MIN} to ${TaskValidator.HOURS_MAX}")
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.tags,
            onValueChange = onTagsChange,
            label = { Text("Tags (comma separated)") },
            isError = tagsError != null,
            supportingText = {
                Text(tagsError ?: "Up to ${TaskValidator.TAGS_MAX} tags")
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Priority", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Priority.entries.forEach { priority ->
                FilterChip(
                    selected = state.priority == priority,
                    onClick = { onPriorityChange(priority) },
                    label = { Text(priority.name) }
                )
            }
        }

        Button(
            onClick = onSave,
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state.isEditing) "Save changes" else "Create task")
        }
    }
}
