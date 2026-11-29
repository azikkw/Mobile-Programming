package com.example.taskflow.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.taskflow.domain.TaskRules
import com.example.taskflow.model.User
import com.example.taskflow.ui.AppViewModelProvider
import com.example.taskflow.ui.components.ConfirmDeleteDialog
import com.example.taskflow.ui.components.EmptyState
import com.example.taskflow.ui.components.FilterRow
import com.example.taskflow.ui.components.SearchField
import com.example.taskflow.ui.components.StatsCard
import com.example.taskflow.ui.components.TaskCard
import com.example.taskflow.ui.components.UserSwitcher

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    snackbarHostState: SnackbarHostState,
    onTaskClick: (Int) -> Unit,
    onAddTask: () -> Unit,
    onImportClick: () -> Unit,
    viewModel: TaskListViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TaskFlow") },
                actions = {
                    TextButton(onClick = onImportClick) {
                        Text("Import")
                    }
                    if (state.isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(12.dp)
                                .size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = viewModel::remindPending) {
                            Icon(Icons.Default.Notifications, contentDescription = "Send reminders")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTask) {
                Icon(Icons.Default.Add, contentDescription = "Add task")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        TaskListContent(
            state = state,
            query = query,
            onQueryChange = viewModel::onQueryChange,
            onFilterChange = viewModel::onFilterChange,
            onUserSelect = viewModel::switchUser,
            onTaskClick = onTaskClick,
            onToggle = viewModel::toggleDone,
            onDelete = viewModel::requestDelete,
            modifier = Modifier.padding(innerPadding)
        )
    }

    state.taskToDelete?.let { task ->
        ConfirmDeleteDialog(
            taskTitle = task.title,
            dependentsCount = state.taskToDeleteDependents,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete
        )
    }
}

@Composable
fun TaskListContent(
    state: TaskListUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onFilterChange: (TaskFilter) -> Unit,
    onUserSelect: (User) -> Unit,
    onTaskClick: (Int) -> Unit,
    onToggle: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "users") {
            UserSwitcher(state.users, state.currentUser, onUserSelect)
        }
        item(key = "stats") {
            StatsCard(state.tasks.size, state.doneCount, state.pendingHours)
        }
        item(key = "search") {
            SearchField(query, onQueryChange)
        }
        item(key = "filters") {
            FilterRow(state.filter, onFilterChange)
        }

        when {
            state.isLoading -> item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.tasks.isEmpty() -> item(key = "empty") {
                EmptyState(
                    title = "No tasks yet",
                    message = "Tap + to create your first task"
                )
            }

            state.visibleTasks.isEmpty() -> item(key = "no_results") {
                EmptyState(
                    title = "No tasks found",
                    message = "Try another search or filter"
                )
            }

            else -> items(items = state.visibleTasks, key = { it.id }) { task ->
                TaskCard(
                    task = task,
                    blockersCount = state.blockersCount[task.id] ?: 0,
                    canDelete = state.currentUser.canDelete(),
                    canToggle = TaskRules.canToggle(task, state.currentUser),
                    onClick = { onTaskClick(task.id) },
                    onToggle = { onToggle(task.id) },
                    onDelete = { onDelete(task.id) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}
