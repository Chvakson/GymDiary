package ru.arifhusnain.gymdiary.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import ru.arifhusnain.gymdiary.ui.exercises.ExercisesScreen
import ru.arifhusnain.gymdiary.ui.exercises.ExercisesViewModel
import ru.arifhusnain.gymdiary.ui.list.WorkoutListScreen
import ru.arifhusnain.gymdiary.ui.list.WorkoutListViewModel
import ru.arifhusnain.gymdiary.ui.templates.TemplatesScreen

enum class DiaryTab(val title: String) {
    Templates("Шаблоны"),
    Workouts("Тренировки"),
    Exercises("Упражнения"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    tab: DiaryTab,
    onTabChange: (DiaryTab) -> Unit,
    listViewModel: WorkoutListViewModel,
    exercisesViewModel: ExercisesViewModel,
    onOpenWorkout: (String) -> Unit,
    onEditTemplate: (String) -> Unit,
    onOpenTemplate: (String) -> Unit,
    onSettings: () -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Дневник") },
                    actions = { SettingsGearButton(onClick = onSettings) },
                )
                PrimaryTabRow(selectedTabIndex = tab.ordinal) {
                    DiaryTab.entries.forEach { item ->
                        Tab(
                            selected = item == tab,
                            onClick = { onTabChange(item) },
                            text = {
                                Text(
                                    item.title,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (tab) {
                DiaryTab.Templates -> {
                    TemplatesScreen(
                        viewModel = listViewModel,
                        onOpenTemplate = onOpenTemplate,
                        embedded = true,
                    )
                }
                DiaryTab.Workouts -> {
                    WorkoutListScreen(
                        viewModel = listViewModel,
                        onOpenWorkout = onOpenWorkout,
                        onEditTemplate = onEditTemplate,
                        embedded = true,
                    )
                }
                DiaryTab.Exercises -> {
                    ExercisesScreen(
                        viewModel = exercisesViewModel,
                        embedded = true,
                    )
                }
            }
        }
    }
}
