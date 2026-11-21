# TaskFlow

TaskFlow is the task manager extended with **MVVM**, **persistent local storage (Room)**,
**Navigation Compose** (list → details → form) and an additional feature: **task dependencies**.

## Screens

| Task details with prerequisites | Adding a prerequisite | Blocked task in the list |
|---|---|---|
| ![Task details](screens/dependencies-detail.png) | ![Add prerequisite](screens/add-prerequisite.png) | ![Blocked task](screens/blocked-task.png) |

## Requirements → implementation

| Requirement | Where |
|---|---|
| `LazyColumn` of custom objects with **stable item keys** | `ui/list/TaskListScreen.kt`: `items(items = state.visibleTasks, key = { it.id })`; picker dialog in `TaskDetailScreen.kt` also uses `key = { it.task.id }` |
| **List and detail screens** with **Navigation Compose** | `ui/navigation/TaskFlowNavHost.kt`: routes `tasks`, `task/{taskId}`, `task_form?taskId={taskId}` |
| **Forms for creating and editing** with **input validation** | `ui/form/TaskFormScreen.kt` + `TaskFormViewModel.kt`, rules in `domain/TaskValidator.kt` |
| **Delete with a confirmation dialog** | `ConfirmDeleteDialog` in `ui/components/Components.kt`, used on the list and detail screens |
| **Additional feature** (multiple interactions, state changes, persistent data) | Task dependencies: `domain/TaskRules.kt`, `data/local/TaskDependencyEntity.kt`, detail screen sections "Prerequisites" / "Required by" |
| **Empty states** and **clear feedback** | `EmptyState` composable (no tasks, no search results, no prerequisites, task not found); Snackbar for every action via `MessageRepository` |
| `ViewModel` + `StateFlow` | `TaskListViewModel`, `TaskDetailViewModel`, `TaskFormViewModel` each expose `uiState: StateFlow<…>` |
| `collectAsStateWithLifecycle()` | All three screens: `val state by viewModel.uiState.collectAsStateWithLifecycle()` |
| Separate UI, ViewModels, Repositories, data sources | Packages `ui/`, `ui/*/…ViewModel.kt`, `data/repository/`, `data/local/` |
| State hoisting and reusable Composables | Stateless `TaskListContent`, `TaskFormContent`, `TaskCard`, `StatusBadge`, `PriorityBadge`, `EmptyState`, `ConfirmDeleteDialog`, … receive state and callbacks |
| User actions through ViewModel methods | Screens only call `viewModel::toggleDone`, `requestDelete`, `save`, `addPrerequisite`, … |
| Room: at least one `Entity` and `DAO` | Entities `TaskEntity`, `TaskDependencyEntity`; DAOs `TaskDao`, `TaskDependencyDao` |
| Complete **CRUD** | Create: form → `addTask`; Read: `observeTasks()`; Update: form / checkbox → `updateTask` / `setDone`; Delete: dialog → `deleteTask` |
| Repository for database access | `data/repository/TaskRepository.kt` (interface) + `OfflineTaskRepository.kt` |
| Room `Flow` updates the Compose UI | `TaskDao.observeAll()` / `TaskDependencyDao.observeAll()` → `combine` in repository → `stateIn` in ViewModels |
| Data persists after restart | Stored in SQLite file `taskflow_database` |
| CRUD and features connected to real UI interactions | Every DAO method is called from a button, checkbox or dialog |
| Changes on one screen are reflected on others | List and detail screens observe the same Room Flow; e.g. completing a task on the detail screen updates the list, statistics and "Blocked" badges |
| Data consistent across navigation and configuration changes | State lives in ViewModels (survive rotation); form input is in `TaskFormViewModel`; navigation arguments come from `SavedStateHandle` |
| No unused/hardcoded database operations | Only sample data is inserted once when the database is created (`TaskFlowDatabase.SeedCallback`); all other operations come from user actions |

## Additional feature: task dependencies

A task can have **prerequisites**: other tasks that must be finished first.
The links are stored in Room (`task_dependencies` table) and affect the state of tasks across the whole app.

**Interactions**

1. On the detail screen tap **Add prerequisite** and pick a task from the dialog.
2. Remove a prerequisite with the ✕ button.
3. Tap a prerequisite or a "Required by" task to open its details.
4. Try to complete or reopen tasks: the rules below decide what is allowed.

**Rules** (`domain/TaskRules.kt`)

| Rule | Feedback |
|---|---|
| A task with unfinished prerequisites is **Blocked** and cannot be completed | Snackbar "Blocked by: …"; red "Blocked" badge; "Waiting for N task(s)" in the list |
| A task cannot be **reopened** while a completed task depends on it | Snackbar "Can't reopen: … depends on it and is already done" |
| A task cannot depend on itself or have the same prerequisite twice | Not offered / shown as disabled |
| **No circular dependencies** (A → B → A) | Disabled in the picker with "Circular: it already depends on …" |
| A completed task cannot get a new unfinished prerequisite | Disabled in the picker with the reason |
| Deleting a task removes its links (`ON DELETE CASCADE`) | The confirmation dialog says how many tasks depend on it |

**State changes:** To do → Blocked (prerequisite added) → To do (prerequisite completed) → Done.
The list has a **Blocked** filter chip, and every card shows how many tasks it is waiting for.

## Screens and navigation

```
TaskListScreen ("tasks")
   │ tap card                      │ tap +
   ▼                               ▼
TaskDetailScreen ("task/{id}")   TaskFormScreen ("task_form")           ← create
   │ tap ✎                         
   ▼                               
TaskFormScreen ("task_form?taskId={id}")                                ← edit
   │ tap a prerequisite / dependent
   ▼
TaskDetailScreen of another task
```

The task id is passed as a navigation argument and read in the ViewModel from `SavedStateHandle`.
After saving, the form closes with `popBackStack()`; after deleting, the detail screen closes.

## Architecture (MVVM)

```
UI (Compose screens, stateless content composables)
   │ events: viewModel.method()          ▲ state: StateFlow + collectAsStateWithLifecycle()
   ▼                                      │
ViewModels (TaskListViewModel, TaskDetailViewModel, TaskFormViewModel)
   │ uses rules from domain/TaskRules, domain/TaskValidator
   ▼
Repositories (TaskRepository → OfflineTaskRepository, SessionRepository, MessageRepository)
   ▼
Room (TaskFlowDatabase → TaskDao, TaskDependencyDao → SQLite)
```

- Composables never touch the repositories or Room.
- ViewModels depend on the repository **interface** `TaskRepository`.
- Business rules are pure functions in `domain/`, shared by all ViewModels.
- Dependencies are created once in `di/AppContainer.kt` (manual DI) and passed to ViewModels by
  `ui/AppViewModelProvider.kt`.

## Project structure

```
app/src/main/java/com/example/taskflow/
  TaskFlowApplication.kt           creates AppContainer
  MainActivity.kt
  model/Models.kt                  Task, Priority, TaskResult, User, Manager
  domain/
    TaskRules.kt                   dependency rules, permissions, toggle rules
    TaskValidator.kt               form validation
  data/
    local/
      TaskEntity.kt                @Entity "tasks"
      TaskDependencyEntity.kt      @Entity "task_dependencies" (foreign keys, cascade)
      Converters.kt                Set<String> <-> String for tags
      TaskDao.kt                   @Dao: CRUD for tasks
      TaskDependencyDao.kt         @Dao: add/remove/observe links
      TaskFlowDatabase.kt          @Database + sample data on first start
    repository/
      TaskRepository.kt            interface
      OfflineTaskRepository.kt     Room implementation
      SessionRepository.kt         users and current user (shared by all screens)
      MessageRepository.kt         feedback messages for the Snackbar
  di/AppContainer.kt
  ui/
    TaskFlowApp.kt                 NavHost + shared SnackbarHostState
    AppViewModel.kt, AppViewModelProvider.kt
    navigation/TaskFlowNavHost.kt  routes and arguments
    components/Components.kt       reusable composables
    list/                          TaskListScreen, TaskListViewModel
    detail/                        TaskDetailScreen, TaskDetailViewModel
    form/                          TaskFormScreen, TaskFormViewModel
    theme/Theme.kt
```

## Data layer: Room

### Entities

```kotlin
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val priority: Priority,          // stored as TEXT
    val estimateHours: Int,
    val assignee: String,
    val tags: Set<String>,           // stored as "a,b" via Converters
    val done: Boolean,
)

@Entity(
    tableName = "task_dependencies",
    primaryKeys = ["task_id", "depends_on_id"],
    foreignKeys = [/* both columns → tasks.id, onDelete = CASCADE */]
)
data class TaskDependencyEntity(val taskId: Int, val dependsOnId: Int)
```

### DAOs

| Operation | Method |
|---|---|
| Read (Flow) | `TaskDao.observeAll()`, `TaskDependencyDao.observeAll()` |
| Create | `TaskDao.insert(task)`, `TaskDependencyDao.insert(link)` |
| Update | `TaskDao.update(task)`, `TaskDao.setDone(id, done)` |
| Delete | `TaskDao.deleteById(id)`, `TaskDependencyDao.delete(link)` |

Write methods are `suspend`, so they run off the main thread. On first creation the database is filled
with the five sample tasks from Assignment #2 and three dependencies (e.g. "Write unit tests" needs "Design database").

## Repository

```kotlin
interface TaskRepository {
    fun observeTasks(): Flow<List<Task>>
    suspend fun addTask(task: Task): Int
    suspend fun updateTask(task: Task)
    suspend fun setDone(id: Int, done: Boolean)
    suspend fun deleteTask(id: Int)
    suspend fun addDependency(taskId: Int, dependsOnId: Int)
    suspend fun removeDependency(taskId: Int, dependsOnId: Int)
}
```

`OfflineTaskRepository.observeTasks()` combines both tables and maps `TaskEntity` rows to the domain model
`Task` (with `dependsOn` filled), so the rest of the app never sees Room classes.

## ViewModels and StateFlow

| ViewModel | Exposes | Main methods |
|---|---|---|
| `TaskListViewModel` | `uiState: StateFlow<TaskListUiState>`, `query: StateFlow<String>` | `toggleDone`, `requestDelete` / `confirmDelete` / `dismissDelete`, `onQueryChange`, `onFilterChange`, `switchUser`, `remindPending` |
| `TaskDetailViewModel` | `uiState: StateFlow<TaskDetailUiState>` | `toggleDone`, `openPicker`, `addPrerequisite`, `removePrerequisite`, `requestDelete` / `confirmDelete` |
| `TaskFormViewModel` | `uiState: StateFlow<TaskFormUiState>` | `onTitleChange`, `onHoursChange`, `onTagsChange`, `onPriorityChange`, `save` |

```kotlin
val uiState: StateFlow<TaskListUiState> = combine(
    taskRepository.observeTasks(), sessionRepository.currentUser, _query, localState
) { tasks, user, query, local -> TaskListUiState(/* … */) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialValue)
```

Screens collect it with `collectAsStateWithLifecycle()`. Dialog flags (`taskToDelete`, `showPicker`,
`showDeleteDialog`) are part of the ViewModel state, so open dialogs survive rotation.

## How Room Flow updates the UI automatically

```
User taps "Mark as done" on the detail screen
   │
   ▼
TaskDetailViewModel.toggleDone() → TaskRules.checkToggle() → repository.setDone() → TaskDao.setDone()
                                                                       │
                                            Room sees that table "tasks" changed
                                                                       ▼
TaskDao.observeAll(): Flow emits → OfflineTaskRepository.observeTasks() emits a new List<Task>
   │
   ├──► TaskDetailViewModel.uiState → detail screen shows "Done"
   └──► TaskListViewModel.uiState   → list checkbox, statistics, "Blocked" badges of dependent tasks
```

There is no manual refresh anywhere: Room is the single source of truth.

## Forms and validation

The same screen is used for **creating** (`task_form`) and **editing** (`task_form?taskId=3`).
Values and errors live in `TaskFormViewModel`, errors are shown under the fields after the first "Save".

| Field | Rules |
|---|---|
| Title | required; at most 50 characters; must be unique (case-insensitive) |
| Estimate (hours) | required; whole number; from 1 to 100 |
| Tags | comma separated; at most 5 tags; each at most 20 characters |
| Priority | LOW / MEDIUM / HIGH chips |

A new task is assigned to the current user. Editing keeps the assignee, status and dependencies.

## How to build and run

1. **File → Open…** and select the `Assignment 3` folder.
2. Wait for **Gradle Sync**.
3. Select an emulator or device (Android 7.0+) and press **Run**.
8. **Empty states:** search for a non-existing title → "No tasks found"; use the "Blocked" filter.
9. **Restart:** close the app completely and open it again: all changes are still there.
10. **Rotation:** rotate the device on the form or with a dialog open: input and dialogs are kept.
