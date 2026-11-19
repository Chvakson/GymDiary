package ru.arifhusnain.gymdiary.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.data.settings.SettingsStore
import ru.arifhusnain.gymdiary.ui.detail.WorkoutDetailViewModel
import ru.arifhusnain.gymdiary.ui.exercises.ExercisesViewModel
import ru.arifhusnain.gymdiary.ui.list.WorkoutListViewModel
import ru.arifhusnain.gymdiary.ui.progress.ProgressViewModel
import ru.arifhusnain.gymdiary.ui.settings.SettingsViewModel
import ru.arifhusnain.gymdiary.ui.templates.TemplateEditViewModel

class AppViewModelFactory(
    private val repository: GymRepository,
    private val settings: SettingsStore? = null,
    private val workoutId: String? = null,
    private val templateId: String? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(WorkoutListViewModel::class.java) ->
                WorkoutListViewModel(repository) as T
            modelClass.isAssignableFrom(WorkoutDetailViewModel::class.java) ->
                WorkoutDetailViewModel(
                    repository,
                    settings ?: error("settings"),
                    workoutId ?: error("workoutId"),
                ) as T
            modelClass.isAssignableFrom(TemplateEditViewModel::class.java) ->
                TemplateEditViewModel(repository, templateId ?: error("templateId")) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(settings ?: error("settings")) as T
            modelClass.isAssignableFrom(ProgressViewModel::class.java) ->
                ProgressViewModel(repository, settings ?: error("settings")) as T
            modelClass.isAssignableFrom(ExercisesViewModel::class.java) ->
                ExercisesViewModel(repository, settings ?: error("settings")) as T
            else -> error("Unknown ViewModel ${modelClass.simpleName}")
        }
    }
}
