package ru.arifhusnain.gymdiary.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.data.settings.SettingsStore

class WorkoutDetailViewModel(
    private val repository: GymRepository,
    private val settings: SettingsStore,
    private val workoutId: String,
) : ViewModel() {
    val detail = repository.observeWorkoutDetail(workoutId).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null,
    )
    val barWeightKg = settings.barWeightKg
    val equipment = settings.equipment

    fun setDone(workoutExerciseId: String, done: Boolean) {
        viewModelScope.launch { repository.setDone(workoutExerciseId, done) }
    }

    fun setNote(workoutExerciseId: String, note: String?) {
        viewModelScope.launch { repository.setExerciseNote(workoutExerciseId, note) }
    }

    fun addSet(workoutExerciseId: String) {
        viewModelScope.launch {
            repository.addEmptySet(workoutExerciseId)
        }
    }

    fun updateSet(set: SetEntity) {
        viewModelScope.launch { repository.updateSet(set) }
    }

    fun deleteSet(set: SetEntity) {
        viewModelScope.launch { repository.deleteSet(set) }
    }

    fun finish() {
        viewModelScope.launch { repository.finishWorkout(workoutId) }
    }

    fun reopen() {
        viewModelScope.launch { repository.reopenWorkout(workoutId) }
    }
}
