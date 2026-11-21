package com.example.taskflow.ui.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskflow.data.repository.MessageRepository
import com.example.taskflow.data.repository.SessionRepository
import com.example.taskflow.data.repository.TaskRepository
import com.example.taskflow.domain.TaskFormErrors
import com.example.taskflow.domain.TaskValidator
import com.example.taskflow.model.Priority
import com.example.taskflow.model.Task
import com.example.taskflow.ui.navigation.TaskFormDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskFormUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val notFound: Boolean = false,
    val title: String = "",
    val hours: String = "",
    val tags: String = "",
    val priority: Priority = Priority.LOW,
    val errors: TaskFormErrors = TaskFormErrors(),
    /** Errors are shown after the first "Save" attempt. */
    val showErrors: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
)

/**
 * ViewModel of the create/edit form. The form state lives here (not in the Composable),
 * so typed values survive screen rotation.
 */
class TaskFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val taskRepository: TaskRepository,
    private val sessionRepository: SessionRepository,
    private val messageRepository: MessageRepository
) : ViewModel() {

    /** `null` = create a new task, otherwise edit the task with this id. */
    private val taskId: Int? = savedStateHandle.get<Int>(TaskFormDestination.TASK_ID_ARG)
        ?.takeIf { it != TaskFormDestination.NEW_TASK_ID }

    private val _uiState = MutableStateFlow(
        TaskFormUiState(isEditing = taskId != null, isLoading = taskId != null)
    )
    val uiState: StateFlow<TaskFormUiState> = _uiState.asStateFlow()

    init {
        if (taskId != null) {
            viewModelScope.launch {
                val task = taskRepository.observeTasks().first().find { it.id == taskId }
                _uiState.update { state ->
                    if (task == null) {
                        state.copy(isLoading = false, notFound = true)
                    } else {
                        state.copy(
                            isLoading = false,
                            title = task.title,
                            hours = task.estimateHours.toString(),
                            tags = task.tags.joinToString(", "),
                            priority = task.priority
                        ).validated()
                    }
                }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value).validated() }

    fun onHoursChange(value: String) = _uiState.update { it.copy(hours = value).validated() }

    fun onTagsChange(value: String) = _uiState.update { it.copy(tags = value).validated() }

    fun onPriorityChange(value: Priority) = _uiState.update { it.copy(priority = value) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading) return

        val errors = TaskValidator.validate(state.title, state.hours, state.tags)
        _uiState.update { it.copy(errors = errors, showErrors = true) }
        if (errors.hasErrors) return

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val tasks = taskRepository.observeTasks().first()
            val title = state.title.trim()

            if (tasks.any { it.id != taskId && it.title.equals(title, ignoreCase = true) }) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errors = it.errors.copy(title = "A task with this title already exists")
                    )
                }
                return@launch
            }

            val hours = state.hours.trim().toInt()
            val tags = TaskValidator.parseTags(state.tags)

            if (taskId == null) {
                taskRepository.addTask(
                    Task(
                        id = 0,
                        title = title,
                        priority = state.priority,
                        estimateHours = hours,
                        assignee = sessionRepository.currentUser.value.name,
                        tags = tags
                    )
                )
                messageRepository.show("Added: $title")
            } else {
                val current = tasks.find { it.id == taskId }
                if (current == null) {
                    _uiState.update { it.copy(isSaving = false, notFound = true) }
                    return@launch
                }
                taskRepository.updateTask(
                    current.copy(
                        title = title,
                        priority = state.priority,
                        estimateHours = hours,
                        tags = tags
                    )
                )
                messageRepository.show("Updated: $title")
            }
            _uiState.update { it.copy(isSaving = false, isSaved = true) }
        }
    }

    private fun TaskFormUiState.validated(): TaskFormUiState =
        copy(errors = TaskValidator.validate(title, hours, tags))
}
