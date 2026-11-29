package com.example.taskflow.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.taskflow.TaskFlowApplication
import com.example.taskflow.ui.detail.TaskDetailViewModel
import com.example.taskflow.ui.form.TaskFormViewModel
import com.example.taskflow.ui.importer.ImportViewModel
import com.example.taskflow.ui.list.TaskListViewModel

object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            AppViewModel(taskFlowApplication().container.messageRepository)
        }
        initializer {
            val container = taskFlowApplication().container
            TaskListViewModel(
                container.taskRepository,
                container.sessionRepository,
                container.messageRepository
            )
        }
        initializer {
            val container = taskFlowApplication().container
            TaskDetailViewModel(
                createSavedStateHandle(),
                container.taskRepository,
                container.sessionRepository,
                container.messageRepository
            )
        }
        initializer {
            val container = taskFlowApplication().container
            TaskFormViewModel(
                createSavedStateHandle(),
                container.taskRepository,
                container.sessionRepository,
                container.messageRepository
            )
        }
        initializer {
            val container = taskFlowApplication().container
            ImportViewModel(
                container.todoRepository,
                container.taskRepository,
                container.sessionRepository,
                container.messageRepository
            )
        }
    }
}

private fun CreationExtras.taskFlowApplication(): TaskFlowApplication =
    this[APPLICATION_KEY] as TaskFlowApplication
