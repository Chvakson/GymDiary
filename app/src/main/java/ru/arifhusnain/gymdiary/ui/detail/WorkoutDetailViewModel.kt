package ru.arifhusnain.gymdiary.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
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
    val catalog = repository.observeExerciseCatalog().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    private val _showCompleted = MutableStateFlow(settings.showCompletedFor(workoutId))
    val showCompleted = _showCompleted.asStateFlow()

    fun setShowCompleted(show: Boolean) {
        settings.setShowCompleted(workoutId, show)
        _showCompleted.value = show
    }

    fun addCatalogExercise(exerciseId: String) {
        viewModelScope.launch {
            repository.addCatalogExerciseToWorkout(workoutId, exerciseId)
        }
    }

    fun setDone(workoutExerciseId: String, done: Boolean) {
        viewModelScope.launch { repository.setDone(workoutExerciseId, done) }
    }

    fun setNote(workoutExerciseId: String, note: String?) {
        viewModelScope.launch { repository.setExerciseNote(workoutExerciseId, note) }
    }

    fun addSet(workoutExerciseId: String) {
        viewModelScope.launch {
            repository.addEmptySet(workoutExerciseId, settings.equipment.value)
        }
    }

    fun updateSet(set: SetEntity) {
        viewModelScope.launch { repository.updateSet(set) }
    }

    fun deleteSet(set: SetEntity) {
        viewModelScope.launch { repository.deleteSet(set) }
    }

    fun removeExercise(workoutExerciseId: String) {
        viewModelScope.launch {
            repository.removeExerciseFromWorkout(workoutExerciseId)
        }
    }

    fun moveExercise(workoutExerciseId: String, delta: Int) {
        viewModelScope.launch {
            repository.moveWorkoutExercise(workoutId, workoutExerciseId, delta)
        }
    }

    fun reorderExercises(orderedIds: List<String>) {
        viewModelScope.launch {
            repository.reorderWorkoutExercises(workoutId, orderedIds)
        }
    }

    fun finish() {
        viewModelScope.launch { repository.finishWorkout(workoutId) }
    }

    fun reopen() {
        viewModelScope.launch { repository.reopenWorkout(workoutId) }
    }

    fun setWarmupNote(note: String?) {
        viewModelScope.launch { repository.setWarmupNote(workoutId, note) }
    }

    fun setCooldownNote(note: String?) {
        viewModelScope.launch { repository.setCooldownNote(workoutId, note) }
    }

    fun setWarmupElapsedMs(elapsedMs: Long) {
        viewModelScope.launch { repository.setWarmupElapsedMs(workoutId, elapsedMs) }
    }

    fun setCooldownElapsedMs(elapsedMs: Long) {
        viewModelScope.launch { repository.setCooldownElapsedMs(workoutId, elapsedMs) }
    }

    fun onWarmupPlay() {
        viewModelScope.launch { repository.markWarmupPlay(workoutId) }
    }

    fun onWarmupStop(elapsedMs: Long) {
        viewModelScope.launch { repository.markWarmupStop(workoutId, elapsedMs) }
    }

    fun onCooldownPlay() {
        viewModelScope.launch { repository.markCooldownPlay(workoutId) }
    }

    fun onCooldownStop(elapsedMs: Long) {
        viewModelScope.launch { repository.markCooldownStop(workoutId, elapsedMs) }
    }

    fun resetWarmupTimer() {
        viewModelScope.launch { repository.resetWarmupTimer(workoutId) }
    }

    fun resetCooldownTimer() {
        viewModelScope.launch { repository.resetCooldownTimer(workoutId) }
    }
}
