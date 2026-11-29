# TaskFlow

Continues the TaskFlow app from Assignment #3. Everything from Assignment #3 works unchanged. New: an **Import tasks** screen that loads tasks from a **REST API**
with **Retrofit** and **Kotlin coroutines**, shows **loading / success / error** states and displays the
result in a **LazyColumn**. A loaded task can be imported into the local Room list.

## Screens

| Imported tasks | Loading | Error |
|---|---|---|
| ![Imported tasks](screens/imported-tasks.png) | ![Loading](screens/loading.png) | ![Error](screens/error.png) |

## Requirements → implementation

| Requirement | Where |
|---|---|
| Kotlin **data classes** for the API response | `data/remote/TodoDto.kt` (`@Serializable data class TodoDto`) |
| **Kotlin coroutines** for asynchronous API requests | `suspend fun getTodos()` in `TodoApiService` and `TodoRepository`; called in `viewModelScope.launch` in `ImportViewModel.loadTodos()` |
| Handle **loading, success and error** states | `sealed interface ImportUiState { Loading, Success, Error }` in `ui/importer/ImportViewModel.kt`; rendered in `ImportScreen.kt` |
| Display the data in **LazyColumn** | `TodoList()` in `ui/importer/ImportScreen.kt` (`items(items, key = { it.todo.id })`) |
| API through **Repository and ViewModel**, not from the UI | `ImportScreen` → `ImportViewModel` → `TodoRepository` → `TodoApiService` (Retrofit) |

## REST API

**JSONPlaceholder** – free test REST API, no key or registration.

| Key | Value |
|---|---|
| Base URL | `https://jsonplaceholder.typicode.com/` |
| Endpoint | `GET /todos?userId=1` |
| Response | JSON array of 20 todos |

```json
[
  { "userId": 1, "id": 1, "title": "delectus aut autem", "completed": false },
  { "userId": 1, "id": 4, "title": "et porro tempora", "completed": true }
]
```

## Architecture

```
ImportScreen (Compose)
   │ events: loadTodos(), importTodo(todo)        ▲ uiState: StateFlow<ImportUiState>
   ▼                                               │ collectAsStateWithLifecycle()
ImportViewModel ──────────────────────────────────┘
   │                                   │
   ▼                                   ▼
TodoRepository (interface)          TaskRepository (Room, from HW3)
   └─ NetworkTodoRepository            └─ imported task is saved here and appears in the task list
        └─ TodoApiService (Retrofit + kotlinx.serialization)
```

The UI never calls Retrofit. Retrofit is created once in `di/AppContainer.kt`:

```kotlin
private val json = Json { ignoreUnknownKeys = true }

private val retrofit = Retrofit.Builder()
    .baseUrl(TodoApiService.BASE_URL)
    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
    .build()
```

## Data classes for the response

```kotlin
@Serializable
data class TodoDto(
    @SerialName("userId") val userId: Int,
    @SerialName("id") val id: Int,
    @SerialName("title") val title: String,
    @SerialName("completed") val completed: Boolean
)
```

The response is a JSON array, so the API returns `List<TodoDto>`.

For the screen, each `TodoDto` is wrapped in `TodoItem(todo, isImported)`, where `isImported` shows
whether a task with this title is already in the local Room list.

## Retrofit service and repository

```kotlin
interface TodoApiService {
    @GET("todos")
    suspend fun getTodos(@Query("userId") userId: Int): List<TodoDto>
}

interface TodoRepository {
    suspend fun getTodos(): List<TodoDto>
}

class NetworkTodoRepository(private val apiService: TodoApiService) : TodoRepository {
    override suspend fun getTodos() = apiService.getTodos(userId = 1)
}
```

`suspend` makes the call asynchronous: Retrofit runs the HTTP request off the main thread and
resumes the coroutine with the parsed list, or throws an exception.

## ViewModel: coroutines and UI states

```kotlin
sealed interface ImportUiState {
    data object Loading : ImportUiState
    data class Success(val items: List<TodoItem>) : ImportUiState
    data class Error(val message: String) : ImportUiState
}

fun loadTodos() {
    viewModelScope.launch {
        requestState.value = RequestState.Loading
        requestState.value = try {
            RequestState.Success(todoRepository.getTodos())
        } catch (e: IOException) {             // no internet, timeout
            RequestState.Error("No connection. Check the internet and try again.")
        } catch (e: HttpException) {           // HTTP 4xx / 5xx
            RequestState.Error("Server error (HTTP ${e.code()}). Try again later.")
        } catch (e: SerializationException) {  // unexpected JSON
            RequestState.Error("Unexpected data received from the server.")
        }
    }
}
```

- The request starts in `init`, so rotating the screen does not repeat it.
- `viewModelScope` cancels the request automatically when the screen is closed.
- `uiState` combines the request state with the Room task list (`combine` + `stateIn`), so the
  "Import" button turns into "Added" as soon as the task is saved.

`importTodo(todo)` saves the task to Room through `TaskRepository` (priority MEDIUM, 1 h, tag `imported`,
assigned to the current user, done = `completed`). A task with the same title is not imported twice.

## UI: Import screen

Open it with **Import** in the top bar of the task list.

| State | What is shown |
|---|---|
| **Loading** | `CircularProgressIndicator` and "Loading tasks…" |
| **Success** | `LazyColumn` of cards: title, Done / To do badge, **Import** button (or disabled **Added**) |
| **Success, empty list** | "Nothing to import" |
| **Error** | Red error message and a **Retry** button |

The ⟳ button in the top bar reloads the list. After **Import**, a Snackbar confirms it and the task
appears in the task list (Room Flow), where all Assignemnt #3 features (edit, delete, dependencies) work on it.

## Project structure (new files)

```
app/src/main/
  AndroidManifest.xml                     + INTERNET permission
  java/com/example/taskflow/
    data/remote/TodoDto.kt                API response data class
    data/remote/TodoApiService.kt         Retrofit interface
    data/repository/TodoRepository.kt     TodoRepository + NetworkTodoRepository
    di/AppContainer.kt                    + Retrofit, TodoRepository
    ui/importer/ImportViewModel.kt        UI states, coroutines
    ui/importer/ImportScreen.kt           Loading / Error / LazyColumn
    ui/navigation/TaskFlowNavHost.kt      + "import" route
    ui/list/TaskListScreen.kt             + "Import" button in the top bar
```

## How to build and run

1. **File → Open…** and select the `Assignment 4` folder.
2. Wait for **Gradle Sync**.
3. Run on an emulator or device **with internet access**.
