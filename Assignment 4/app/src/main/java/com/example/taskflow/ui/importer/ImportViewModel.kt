package com.example.taskflow.ui.importer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskflow.data.remote.TodoDto
import com.example.taskflow.data.repository.MessageRepository
import com.example.taskflow.data.repository.SessionRepository
import com.example.taskflow.data.repository.TaskRepository
import com.example.taskflow.data.repository.TodoRepository
import com.example.taskflow.domain.TaskValidator
import com.example.taskflow.model.Priority
import com.example.taskflow.model.Task
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

data class TodoItem(
    val todo: TodoDto,
    val isImported: Boolean
)

sealed interface ImportUiState {
    data object Loading : ImportUiState
    data class Success(val items: List<TodoItem>) : ImportUiState
    data class Error(val message: String) : ImportUiState
}

private sealed interface RequestState {
    data object Loading : RequestState
    data class Success(val todos: List<TodoDto>) : RequestState
    data class Error(val message: String) : RequestState
}

class ImportViewModel(
    private val todoRepository: TodoRepository,
    private val taskRepository: TaskRepository,
    private val sessionRepository: SessionRepository,
    private val messageRepository: MessageRepository
) : ViewModel() {
    private val requestState = MutableStateFlow<RequestState>(RequestState.Loading)

    val uiState: StateFlow<ImportUiState> = combine(
        requestState,
        taskRepository.observeTasks()
    ) { request, tasks ->
        when (request) {
            RequestState.Loading -> ImportUiState.Loading
            is RequestState.Error -> ImportUiState.Error(request.message)
            is RequestState.Success -> {
                val localTitles = tasks.map { it.title.lowercase() }.toSet()
                ImportUiState.Success(
                    request.todos.map { todo ->
                        TodoItem(todo, isImported = todo.toTaskTitle().lowercase() in localTitles)
                    }
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ImportUiState.Loading
    )

    init {
        loadTodos()
    }

    fun loadTodos() {
        viewModelScope.launch {
            requestState.value = RequestState.Loading
            requestState.value = try {
                RequestState.Success(todoRepository.getTodos())
            } catch (e: IOException) {
                RequestState.Error("No connection. Check the internet and try again.")
            } catch (e: HttpException) {
                RequestState.Error("Server error (HTTP ${e.code()}). Try again later.")
            } catch (e: SerializationException) {
                RequestState.Error("Unexpected data received from the server.")
            }
        }
    }

    fun importTodo(todo: TodoDto) {
        viewModelScope.launch {
            val title = todo.toTaskTitle()
            val tasks = taskRepository.observeTasks().first()
            if (tasks.any { it.title.equals(title, ignoreCase = true) }) {
                messageRepository.show("Already in your list: $title")
                return@launch
            }
            taskRepository.addTask(
                Task(
                    id = 0,
                    title = title,
                    priority = Priority.MEDIUM,
                    estimateHours = 1,
                    assignee = sessionRepository.currentUser.value.name,
                    tags = setOf("imported"),
                    done = todo.completed
                )
            )
            messageRepository.show("Imported: $title")
        }
    }

    private fun TodoDto.toTaskTitle(): String = title.trim().take(TaskValidator.TITLE_MAX_LENGTH).trim()

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
