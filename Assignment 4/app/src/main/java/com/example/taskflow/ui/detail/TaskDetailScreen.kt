package com.example.taskflow.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.taskflow.model.Task
import com.example.taskflow.ui.AppViewModelProvider
import com.example.taskflow.ui.components.ConfirmDeleteDialog
import com.example.taskflow.ui.components.EmptyState
import com.example.taskflow.ui.components.PriorityBadge
import com.example.taskflow.ui.components.StatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onEditTask: (Int) -> Unit,
    onTaskClick: (Int) -> Unit,
    viewModel: TaskDetailViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) onNavigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Task details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val task = state.task
                    if (task != null) {
                        IconButton(onClick = { onEditTask(task.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit task")
                        }
                        if (state.canDelete) {
                            IconButton(onClick = viewModel::requestDelete) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete task",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val task = state.task
        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            task == null -> EmptyState(
                title = "Task not found",
                message = "It may have been deleted",
                modifier = Modifier.padding(innerPadding)
            )

            else -> TaskDetailContent(
                task = task,
                state = state,
                onToggle = viewModel::toggleDone,
                onAddPrerequisite = viewModel::openPicker,
                onRemovePrerequisite = viewModel::removePrerequisite,
                onTaskClick = onTaskClick,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    val task = state.task
    if (state.showDeleteDialog && task != null) {
        ConfirmDeleteDialog(
            taskTitle = task.title,
            dependentsCount = state.dependents.size,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete
        )
    }

    if (state.showPicker) {
        PrerequisitePickerDialog(
            options = state.options,
            onSelect = viewModel::addPrerequisite,
            onDismiss = viewModel::closePicker
        )
    }
}

@Composable
private fun TaskDetailContent(
    task: Task,
    state: TaskDetailUiState,
    onToggle: () -> Unit,
    onAddPrerequisite: () -> Unit,
    onRemovePrerequisite: (Task) -> Unit,
    onTaskClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(task.title, style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusBadge(done = task.done, blocked = state.isBlocked)
            PriorityBadge(task.priority)
        }

        InfoRow("Assignee", task.assignee)
        InfoRow("Estimate", "${task.estimateHours}h")
        InfoRow("Tags", task.tags.ifEmpty { setOf("none") }.joinToString(", "))

        if (task.done) {
            OutlinedButton(onClick = onToggle, enabled = state.canToggle) {
                Text("Reopen task")
            }
        } else {
            Button(onClick = onToggle, enabled = state.canToggle) {
                Text("Mark as done")
            }
        }
        if (!state.canToggle) {
            Text(
                text = "Only ${task.assignee} can change the status of this task",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider()

        SectionHeader("Prerequisites", "Must be done before this task")
        if (state.prerequisites.isEmpty()) {
            Text(
                "No prerequisites",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            state.prerequisites.forEach { prerequisite ->
                DependencyRow(
                    task = prerequisite,
                    onClick = { onTaskClick(prerequisite.id) },
                    onRemove = { onRemovePrerequisite(prerequisite) }
                )
            }
        }
        OutlinedButton(onClick = onAddPrerequisite) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text("Add prerequisite", modifier = Modifier.padding(start = 8.dp))
        }

        HorizontalDivider()

        SectionHeader("Required by", "Tasks waiting for this one")
        if (state.dependents.isEmpty()) {
            Text(
                "No task depends on this one",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            state.dependents.forEach { dependent ->
                DependencyRow(
                    task = dependent,
                    onClick = { onTaskClick(dependent.id) },
                    onRemove = null
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DependencyRow(
    task: Task,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (task.done) Icons.Default.CheckCircle else Icons.Default.Lock,
                contentDescription = if (task.done) "Done" else "Not done",
                tint = if (task.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            )
            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Close, contentDescription = "Remove prerequisite")
                }
            }
        }
    }
}

@Composable
private fun PrerequisitePickerDialog(
    options: List<PrerequisiteOption>,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add prerequisite") },
        text = {
            if (options.isEmpty()) {
                Text("There are no other tasks to add")
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(items = options, key = { it.task.id }) { option ->
                        val enabled = option.disabledReason == null
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = enabled) { onSelect(option.task.id) }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = option.task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (enabled) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            if (option.disabledReason != null) {
                                Text(
                                    text = option.disabledReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
