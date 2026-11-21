package com.example.taskflow.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.example.taskflow.ui.navigation.TaskFlowNavHost
import kotlinx.coroutines.flow.collectLatest

@Composable
fun TaskFlowApp(
    navController: NavHostController = rememberNavController(),
    appViewModel: AppViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(appViewModel) {
        appViewModel.messages.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    TaskFlowNavHost(
        navController = navController,
        snackbarHostState = snackbarHostState
    )
}
