package com.example.taskflow.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskflow.data.repository.MessageRepository
import com.example.taskflow.data.repository.SessionRepository
import com.example.taskflow.data.repository.TaskRepository
import com.example.taskflow.domain.TaskRules
import com.example.taskflow.domain.toMessage
import com.example.taskflow.model.Priority
import com.example.taskflow.model.Task
import com.example.taskflow.model.TaskResult
import com.example.taskflow.model.User
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TaskFilter(val label: String) {
    ALL("All"), ACTIVE("Active"), DONE("Done"), HIGH("High"), BLOCKED("Blocked")
}

/** UI state of the task list screen. */
data class TaskListUiState(
    val tasks: List<Task> = emptyList(),
    val users: List<User> = emptyList(),
    val currentUser: User,
    val query: String = "",
    val filter: TaskFilter = TaskFilter.ALL,
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val taskToDelete: Task? = null
) {
    /** Number of unfinished prerequisites for every task (0 = not blocked). */
    val blockersCount: Map<Int, Int> =
        tasks.associate { task -> task.id to if (task.done) 0 else TaskRules.blockersOf(task, tasks).size }

    val visibleTasks: List<Task> = tasks
        .filter { task ->
            when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.ACTIVE -> !task.done
                TaskFilter.DONE -> task.done
                TaskFilter.HIGH -> task.priority == Priority.HIGH
                TaskFilter.BLOCKED -> (blockersCount[task.id] ?: 0) > 0
            }
        }
        .filter { task ->
            query.isBlank() ||
                task.title.contains(query, ignoreCase = true) ||
                task.tags.any { it.contains(query, ignoreCase = true) }
        }

    val doneCount: Int get() = tasks.count { it.done }

    val pendingHours: Int
        get() = tasks.filter { !it.done }
            .map { it.estimateHours }
            .reduceOrNull { acc, h -> acc + h } ?: 0

    /** How many tasks depend on the task in the delete dialog. */
    val taskToDeleteDependents: Int
        get() = taskToDelete?.let { TaskRules.dependentsOf(it, tasks).size } ?: 0
}

private data class ListLocalState(
    val filter: TaskFilter = TaskFilter.ALL,
    val isSending: Boolean = false,
    val taskToDeleteId: Int? = null
)

/**
 * ViewModel of the list screen.
 * Tasks come from Room (Flow) through [TaskRepository]; every user action is a method here.
 */
class TaskListViewModel(
    private val taskRepository: TaskRepository,
    private val sessionRepository: SessionRepository,
    private val messageRepository: MessageRepository
) : ViewModel() {

    /** Search text is exposed separately so the TextField updates without delay. */
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val localState = MutableStateFlow(ListLocalState())

    val uiState: StateFlow<TaskListUiState> = combine(
        taskRepository.observeTasks(),
        sessionRepository.currentUser,
        _query,
        localState
    ) { tasks, user, query, local ->
        TaskListUiState(
            tasks = tasks,
            users = sessionRepository.users,
            currentUser = user,
            query = query,
            filter = local.filter,
            isLoading = false,
            isSending = local.isSending,
            taskToDelete = local.taskToDeleteId?.let { id -> tasks.find { it.id == id } }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = TaskListUiState(
            users = sessionRepository.users,
            currentUser = sessionRepository.currentUser.value
        )
    )

    fun onQueryChange(query: String) {
        _query.value = query
    }

    fun onFilterChange(filter: TaskFilter) {
        localState.update { it.copy(filter = filter) }
    }

    fun switchUser(user: User) {
        sessionRepository.switchUser(user)
        messageRepository.show("Switched to ${user.name}")
    }

    fun toggleDone(id: Int) {
        val state = uiState.value
        val task = state.tasks.find { it.id == id } ?: return
        when (val result = TaskRules.checkToggle(task, state.tasks, state.currentUser)) {
            is TaskResult.Success -> viewModelScope.launch {
                taskRepository.setDone(id, result.task.done)
                messageRepository.show(result.toMessage(if (result.task.done) "Completed" else "Reopened"))
            }
            else -> messageRepository.show(result.toMessage(""))
        }
    }

    /** Opens the confirmation dialog if the current user is allowed to delete. */
    fun requestDelete(id: Int) {
        val state = uiState.value
        val task = state.tasks.find { it.id == id }
        when (val result = TaskRules.checkDelete(state.currentUser, task, id)) {
            is TaskResult.Success -> localState.update { it.copy(taskToDeleteId = id) }
            else -> messageRepository.show(result.toMessage(""))
        }
    }

    fun dismissDelete() {
        localState.update { it.copy(taskToDeleteId = null) }
    }

    fun confirmDelete() {
        val task = uiState.value.taskToDelete
        localState.update { it.copy(taskToDeleteId = null) }
        if (task == null) return
        viewModelScope.launch {
            taskRepository.deleteTask(task.id)
            messageRepository.show("Deleted: ${task.title}")
        }
    }

    /** From HW2: suspend function called in viewModelScope. */
    fun remindPending() {
        if (localState.value.isSending) return
        viewModelScope.launch {
            localState.update { it.copy(isSending = true) }
            val count = sendReminders(uiState.value.tasks.filter { !it.done })
            localState.update { it.copy(isSending = false) }
            messageRepository.show(
                if (count == 0) "Nothing to remind about" else "Reminders sent for $count task(s)"
            )
        }
    }

    private suspend fun sendReminders(tasks: List<Task>): Int {
        delay(1000)
        return tasks.size
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
