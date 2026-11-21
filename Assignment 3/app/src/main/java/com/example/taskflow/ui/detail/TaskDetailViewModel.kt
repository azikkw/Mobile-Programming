package com.example.taskflow.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskflow.data.repository.MessageRepository
import com.example.taskflow.data.repository.SessionRepository
import com.example.taskflow.data.repository.TaskRepository
import com.example.taskflow.domain.TaskRules
import com.example.taskflow.domain.toMessage
import com.example.taskflow.model.Task
import com.example.taskflow.model.TaskResult
import com.example.taskflow.model.User
import com.example.taskflow.ui.navigation.TaskDetailDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A task that can be offered as a prerequisite; [disabledReason] is set when it is not allowed. */
data class PrerequisiteOption(
    val task: Task,
    val disabledReason: String?
)

data class TaskDetailUiState(
    val isLoading: Boolean = true,
    val task: Task? = null,
    val currentUser: User,
    val prerequisites: List<Task> = emptyList(),
    val dependents: List<Task> = emptyList(),
    val options: List<PrerequisiteOption> = emptyList(),
    val showPicker: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val isDeleted: Boolean = false
) {
    val isBlocked: Boolean get() = task != null && !task.done && prerequisites.any { !it.done }
    val canToggle: Boolean get() = task != null && TaskRules.canToggle(task, currentUser)
    val canDelete: Boolean get() = currentUser.canDelete()
}

private data class DetailLocalState(
    val showPicker: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val isDeleted: Boolean = false
)

/**
 * ViewModel of the detail screen. Observes the same Room Flow as the list,
 * so changes made here appear on the list immediately (and vice versa).
 */
class TaskDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val taskRepository: TaskRepository,
    private val sessionRepository: SessionRepository,
    private val messageRepository: MessageRepository
) : ViewModel() {

    private val taskId: Int = checkNotNull(savedStateHandle[TaskDetailDestination.TASK_ID_ARG])

    private val localState = MutableStateFlow(DetailLocalState())

    val uiState: StateFlow<TaskDetailUiState> = combine(
        taskRepository.observeTasks(),
        sessionRepository.currentUser,
        localState
    ) { tasks, user, local ->
        val task = tasks.find { it.id == taskId }
        TaskDetailUiState(
            isLoading = false,
            task = task,
            currentUser = user,
            prerequisites = task?.let { TaskRules.prerequisitesOf(it, tasks) }.orEmpty(),
            dependents = task?.let { TaskRules.dependentsOf(it, tasks) }.orEmpty(),
            options = task?.let { current -> buildOptions(current, tasks) }.orEmpty(),
            showPicker = local.showPicker,
            showDeleteDialog = local.showDeleteDialog,
            isDeleted = local.isDeleted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = TaskDetailUiState(currentUser = sessionRepository.currentUser.value)
    )

    fun toggleDone() {
        viewModelScope.launch {
            val tasks = taskRepository.observeTasks().first()
            val task = tasks.find { it.id == taskId } ?: return@launch
            val user = sessionRepository.currentUser.value
            when (val result = TaskRules.checkToggle(task, tasks, user)) {
                is TaskResult.Success -> {
                    taskRepository.setDone(taskId, result.task.done)
                    messageRepository.show(
                        result.toMessage(if (result.task.done) "Completed" else "Reopened")
                    )
                }
                else -> messageRepository.show(result.toMessage(""))
            }
        }
    }

    fun openPicker() {
        localState.update { it.copy(showPicker = true) }
    }

    fun closePicker() {
        localState.update { it.copy(showPicker = false) }
    }

    fun addPrerequisite(prerequisiteId: Int) {
        localState.update { it.copy(showPicker = false) }
        viewModelScope.launch {
            val tasks = taskRepository.observeTasks().first()
            val task = tasks.find { it.id == taskId } ?: return@launch
            val prerequisite = tasks.find { it.id == prerequisiteId } ?: return@launch
            when (val result = TaskRules.checkAddPrerequisite(task, prerequisite, tasks)) {
                is TaskResult.Success -> {
                    taskRepository.addDependency(taskId, prerequisiteId)
                    messageRepository.show("\"${task.title}\" now depends on \"${prerequisite.title}\"")
                }
                else -> messageRepository.show(result.toMessage(""))
            }
        }
    }

    fun removePrerequisite(prerequisite: Task) {
        viewModelScope.launch {
            taskRepository.removeDependency(taskId, prerequisite.id)
            messageRepository.show("Removed prerequisite: ${prerequisite.title}")
        }
    }

    fun requestDelete() {
        val state = uiState.value
        when (val result = TaskRules.checkDelete(state.currentUser, state.task, taskId)) {
            is TaskResult.Success -> localState.update { it.copy(showDeleteDialog = true) }
            else -> messageRepository.show(result.toMessage(""))
        }
    }

    fun dismissDelete() {
        localState.update { it.copy(showDeleteDialog = false) }
    }

    fun confirmDelete() {
        val task = uiState.value.task
        localState.update { it.copy(showDeleteDialog = false) }
        if (task == null) return
        viewModelScope.launch {
            // Mark as deleted first, so the screen closes instead of showing "not found".
            localState.update { it.copy(isDeleted = true) }
            taskRepository.deleteTask(taskId)
            messageRepository.show("Deleted: ${task.title}")
        }
    }

    private fun buildOptions(task: Task, tasks: List<Task>): List<PrerequisiteOption> =
        tasks
            .filter { it.id != task.id && it.id !in task.dependsOn }
            .map { candidate ->
                val result = TaskRules.checkAddPrerequisite(task, candidate, tasks)
                PrerequisiteOption(
                    task = candidate,
                    disabledReason = (result as? TaskResult.Failure)?.reason
                )
            }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
