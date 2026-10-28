package ru.arifhusnain.gymdiary.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.data.settings.SettingsStore

class WorkoutDetailViewModel(
    private val repository: GymRepository,
    settings: SettingsStore,
    private val workoutId: String,
) : ViewModel() {
    val detail = repository.observeWorkoutDetail(workoutId).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null,
    )
    val barWeightKg = settings.barWeightKg

    private val _copyUndoEvent = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val copyUndoEvent: SharedFlow<Int> = _copyUndoEvent.asSharedFlow()

    private var undo: Pair<String, List<SetEntity>>? = null
    private var copySeq = 0

    fun setDone(workoutExerciseId: String, done: Boolean) {
        viewModelScope.launch { repository.setDone(workoutExerciseId, done) }
    }

    fun setNote(workoutExerciseId: String, note: String?) {
        viewModelScope.launch { repository.setExerciseNote(workoutExerciseId, note) }
    }

    fun copyLast(workoutExerciseId: String) {
        viewModelScope.launch {
            val snapshot = repository.getSets(workoutExerciseId)
            val ok = repository.copyLastSession(workoutExerciseId)
            if (ok) {
                undo = workoutExerciseId to snapshot
                copySeq += 1
                _copyUndoEvent.emit(copySeq)
            }
        }
    }

    fun undoCopyLast() {
        val pending = undo ?: return
        undo = null
        viewModelScope.launch {
            repository.replaceSets(pending.first, pending.second)
        }
    }

    fun addSet(workoutExerciseId: String, kind: LoadKind) {
        viewModelScope.launch { repository.addEmptySet(workoutExerciseId, kind) }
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
