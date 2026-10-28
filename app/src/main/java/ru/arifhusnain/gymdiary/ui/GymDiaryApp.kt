package ru.arifhusnain.gymdiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.arifhusnain.gymdiary.GymDiaryApplication
import ru.arifhusnain.gymdiary.ui.detail.WorkoutDetailScreen
import ru.arifhusnain.gymdiary.ui.detail.WorkoutDetailViewModel
import ru.arifhusnain.gymdiary.ui.list.WorkoutListScreen
import ru.arifhusnain.gymdiary.ui.list.WorkoutListViewModel
import ru.arifhusnain.gymdiary.ui.settings.SettingsScreen
import ru.arifhusnain.gymdiary.ui.settings.SettingsViewModel
import ru.arifhusnain.gymdiary.ui.templates.TemplateEditScreen
import ru.arifhusnain.gymdiary.ui.templates.TemplateEditViewModel
import ru.arifhusnain.gymdiary.ui.templates.TemplatesScreen

@Composable
fun GymDiaryApp() {
    val app = LocalContext.current.applicationContext as GymDiaryApplication
    val repo = app.container.repository
    val settings = app.container.settings
    val nav = rememberNavController()
    val openTemplates = { nav.navigate("templates") { launchSingleTop = true } }
    val openSettings = { nav.navigate("settings") { launchSingleTop = true } }

    NavHost(navController = nav, startDestination = "list") {
        composable("list") {
            val vm: WorkoutListViewModel = viewModel(
                factory = AppViewModelFactory(repo),
            )
            WorkoutListScreen(
                viewModel = vm,
                onOpenWorkout = { nav.navigate("detail/$it") },
                onOpenTemplates = openTemplates,
                onOpenSettings = openSettings,
                onEditTemplate = { nav.navigate("template/$it") },
            )
        }
        composable("templates") {
            val vm: WorkoutListViewModel = viewModel(
                factory = AppViewModelFactory(repo),
            )
            TemplatesScreen(
                viewModel = vm,
                onOpenTemplate = { nav.navigate("template/$it") },
                onSettings = openSettings,
                onBack = { nav.popBackStack() },
            )
        }
        composable("settings") {
            val vm: SettingsViewModel = viewModel(
                factory = AppViewModelFactory(repo, settings = settings),
            )
            SettingsScreen(
                viewModel = vm,
                onTemplates = openTemplates,
                onBack = { nav.popBackStack() },
            )
        }
        composable(
            route = "detail/{workoutId}",
            arguments = listOf(navArgument("workoutId") { type = NavType.StringType }),
        ) { entry ->
            val id = entry.arguments?.getString("workoutId") ?: return@composable
            val vm: WorkoutDetailViewModel = viewModel(
                factory = AppViewModelFactory(repo, settings = settings, workoutId = id),
            )
            WorkoutDetailScreen(
                viewModel = vm,
                onBack = { nav.popBackStack() },
                onOpenTemplates = openTemplates,
                onOpenSettings = openSettings,
            )
        }
        composable(
            route = "template/{templateId}",
            arguments = listOf(navArgument("templateId") { type = NavType.StringType }),
        ) { entry ->
            val id = entry.arguments?.getString("templateId") ?: return@composable
            val vm: TemplateEditViewModel = viewModel(
                factory = AppViewModelFactory(repo, templateId = id),
            )
            val name by produceState(initialValue = "", id) {
                value = repo.getTemplate(id)?.name.orEmpty()
            }
            TemplateEditScreen(
                title = name.ifBlank { "Шаблон" },
                viewModel = vm,
                onBack = { nav.popBackStack() },
            )
        }
    }
}
