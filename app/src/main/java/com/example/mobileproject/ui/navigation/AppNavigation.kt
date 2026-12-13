package com.example.mobileproject.ui.navigation

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mobileproject.agent.AssistantViewModel
import com.example.mobileproject.agent.AssistantViewModelFactory
import com.example.mobileproject.ui.addedit.AddEditTaskScreen
import com.example.mobileproject.ui.assistant.AssistantScreen
import com.example.mobileproject.ui.details.TaskDetailsScreen
import com.example.mobileproject.ui.list.TaskListScreen
import com.example.mobileproject.viewmodel.TaskViewModel

@Composable
fun AppNavigation(viewModel: TaskViewModel) {
    val navController = rememberNavController()
    val application = LocalContext.current.applicationContext as Application
    // Scoped to the Activity, so the conversation survives leaving and re-opening the screen.
    val assistantViewModel: AssistantViewModel = viewModel(
        factory = AssistantViewModelFactory(application)
    )

    NavHost(navController = navController, startDestination = Routes.LIST) {

        composable(Routes.LIST) {
            TaskListScreen(
                viewModel = viewModel,
                onAddClick = { navController.navigate(Routes.addEdit()) },
                onTaskClick = { id -> navController.navigate(Routes.details(id)) },
                onAssistantClick = { navController.navigate(Routes.ASSISTANT) }
            )
        }

        composable(Routes.ASSISTANT) {
            AssistantScreen(
                viewModel = assistantViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.ADD_EDIT,
            arguments = listOf(navArgument("taskId") { type = NavType.LongType })
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getLong("taskId") ?: -1L
            AddEditTaskScreen(
                taskId = taskId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.DETAILS,
            arguments = listOf(navArgument("taskId") { type = NavType.LongType })
        ) { backStackEntry ->
            val taskId = backStackEntry.arguments?.getLong("taskId") ?: return@composable
            TaskDetailsScreen(
                taskId = taskId,
                viewModel = viewModel,
                onEdit = { id -> navController.navigate(Routes.addEdit(id)) },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
