package ru.arifhusnain.gymdiary.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ru.arifhusnain.gymdiary.GymDiaryApplication
import ru.arifhusnain.gymdiary.ui.detail.WorkoutDetailScreen
import ru.arifhusnain.gymdiary.ui.detail.WorkoutDetailViewModel
import ru.arifhusnain.gymdiary.ui.exercises.ExercisesViewModel
import ru.arifhusnain.gymdiary.ui.list.WorkoutListViewModel
import ru.arifhusnain.gymdiary.ui.progress.ProgressScreen
import ru.arifhusnain.gymdiary.ui.progress.ProgressViewModel
import ru.arifhusnain.gymdiary.ui.settings.SettingsScreen
import ru.arifhusnain.gymdiary.ui.settings.SettingsViewModel
import ru.arifhusnain.gymdiary.ui.templates.TemplateEditScreen
import ru.arifhusnain.gymdiary.ui.templates.TemplateEditViewModel

private const val ROUTE_DIARY = "diary"
private const val ROUTE_PROGRESS = "progress"
private const val ROUTE_SETTINGS = "settings"

@Composable
fun GymDiaryApp() {
    val app = LocalContext.current.applicationContext as GymDiaryApplication
    val repo = app.container.repository
    val settings = app.container.settings
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBottomBar = route == ROUTE_DIARY || route == ROUTE_PROGRESS
    var diaryTab by rememberSaveable { mutableStateOf(DiaryTab.Workouts) }
    val openSettings = {
        nav.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = route == ROUTE_PROGRESS,
                        onClick = {
                            nav.navigate(ROUTE_PROGRESS) {
                                launchSingleTop = true
                                restoreState = true
                                popUpTo(nav.graph.startDestinationId) { saveState = true }
                            }
                        },
                        icon = { Icon(Icons.Outlined.Insights, contentDescription = null) },
                        label = { Text("Прогресс") },
                    )
                    NavigationBarItem(
                        selected = route == ROUTE_DIARY,
                        onClick = {
                            nav.navigate(ROUTE_DIARY) {
                                launchSingleTop = true
                                restoreState = true
                                popUpTo(nav.graph.startDestinationId) { saveState = true }
                            }
                        },
                        icon = { Icon(Icons.Outlined.FitnessCenter, contentDescription = null) },
                        label = { Text("Дневник") },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = ROUTE_DIARY,
            modifier = Modifier.padding(padding),
        ) {
            composable(ROUTE_DIARY) {
                val listVm: WorkoutListViewModel = viewModel(
                    factory = AppViewModelFactory(repo),
                )
                val exercisesVm: ExercisesViewModel = viewModel(
                    factory = AppViewModelFactory(repo, settings = settings),
                )
                DiaryScreen(
                    tab = diaryTab,
                    onTabChange = { diaryTab = it },
                    listViewModel = listVm,
                    exercisesViewModel = exercisesVm,
                    onOpenWorkout = { nav.navigate("detail/$it") },
                    onEditTemplate = { nav.navigate("template/$it") },
                    onOpenTemplate = { nav.navigate("template/$it") },
                    onSettings = openSettings,
                )
            }
            composable(ROUTE_PROGRESS) {
                val vm: ProgressViewModel = viewModel(
                    factory = AppViewModelFactory(repo, settings = settings),
                )
                ProgressScreen(
                    viewModel = vm,
                    onSettings = openSettings,
                )
            }
            composable(ROUTE_SETTINGS) {
                val vm: SettingsViewModel = viewModel(
                    factory = AppViewModelFactory(repo, settings = settings),
                )
                SettingsScreen(
                    viewModel = vm,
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
                TemplateEditScreen(
                    viewModel = vm,
                    onBack = { nav.popBackStack() },
                    onOpenSettings = openSettings,
                )
            }
        }
    }
}
