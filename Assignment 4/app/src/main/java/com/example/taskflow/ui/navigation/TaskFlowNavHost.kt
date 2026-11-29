package com.example.taskflow.ui.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.taskflow.ui.detail.TaskDetailScreen
import com.example.taskflow.ui.form.TaskFormScreen
import com.example.taskflow.ui.importer.ImportScreen
import com.example.taskflow.ui.list.TaskListScreen

object TaskListDestination {
    const val ROUTE = "tasks"
}

object ImportDestination {
    const val ROUTE = "import"
}

object TaskDetailDestination {
    const val TASK_ID_ARG = "taskId"
    const val ROUTE = "task/{$TASK_ID_ARG}"
    fun createRoute(taskId: Int) = "task/$taskId"
}

object TaskFormDestination {
    const val TASK_ID_ARG = "taskId"
    const val NEW_TASK_ID = -1
    const val ROUTE = "task_form?$TASK_ID_ARG={$TASK_ID_ARG}"
    fun createRoute(taskId: Int? = null) =
        if (taskId == null) "task_form" else "task_form?$TASK_ID_ARG=$taskId"
}

@Composable
fun TaskFlowNavHost(
    navController: NavHostController,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = TaskListDestination.ROUTE,
        modifier = modifier
    ) {
        composable(route = TaskListDestination.ROUTE) {
            TaskListScreen(
                snackbarHostState = snackbarHostState,
                onTaskClick = { id -> navController.navigate(TaskDetailDestination.createRoute(id)) },
                onAddTask = { navController.navigate(TaskFormDestination.createRoute()) },
                onImportClick = { navController.navigate(ImportDestination.ROUTE) }
            )
        }

        composable(route = ImportDestination.ROUTE) {
            ImportScreen(
                snackbarHostState = snackbarHostState,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = TaskDetailDestination.ROUTE,
            arguments = listOf(
                navArgument(TaskDetailDestination.TASK_ID_ARG) { type = NavType.IntType }
            )
        ) {
            TaskDetailScreen(
                snackbarHostState = snackbarHostState,
                onNavigateBack = { navController.popBackStack() },
                onEditTask = { id -> navController.navigate(TaskFormDestination.createRoute(id)) },
                onTaskClick = { id -> navController.navigate(TaskDetailDestination.createRoute(id)) }
            )
        }

        composable(
            route = TaskFormDestination.ROUTE,
            arguments = listOf(
                navArgument(TaskFormDestination.TASK_ID_ARG) {
                    type = NavType.IntType
                    defaultValue = TaskFormDestination.NEW_TASK_ID
                }
            )
        ) {
            TaskFormScreen(
                snackbarHostState = snackbarHostState,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
