package ru.arifhusnain.gymdiary.ui.detail

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.data.settings.SettingsStore
import ru.arifhusnain.gymdiary.domain.RestSets

data class RestTimerUiState(
    val active: Boolean = false,
    val collapsed: Boolean = false,
    val running: Boolean = false,
    val remainingMs: Long = 0L,
    val durationSec: Int = SettingsStore.DEFAULT_REST_DURATION_SEC,
    /** Changes when a rest finishes so UI can play alert once. */
    val finishedPulse: Long = 0L,
)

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
    val restAlertEnabled = settings.restAlertEnabled

    private val _showCompleted = MutableStateFlow(settings.showCompletedFor(workoutId))
    val showCompleted = _showCompleted.asStateFlow()

    private val _rest = MutableStateFlow(
        RestTimerUiState(durationSec = settings.restDurationSec.value),
    )
    val restTimer = _rest.asStateFlow()

    private var restDebounceJob: Job? = null
    private var restTickerJob: Job? = null
    private var restEndsAtElapsed: Long = 0L
    private var restPausedRemainingMs: Long = 0L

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
        viewModelScope.launch {
            repository.updateSet(set)
            val isSuperset = detail.value
                ?.exercises
                ?.find { it.workoutExercise.id == set.workoutExerciseId }
                ?.workoutExercise
                ?.isSuperset == true
            if (RestSets.isReady(set, isSuperset)) {
                scheduleRestStart()
            }
        }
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

    fun toggleRestCollapsed() {
        if (!_rest.value.active) return
        _rest.update { it.copy(collapsed = !it.collapsed) }
    }

    fun pauseResumeRest() {
        val cur = _rest.value
        if (!cur.active) return
        if (cur.running) {
            restPausedRemainingMs = remainingNow()
            restTickerJob?.cancel()
            _rest.update {
                it.copy(running = false, remainingMs = restPausedRemainingMs)
            }
        } else {
            startTicker(restPausedRemainingMs.coerceAtLeast(0L))
        }
    }

    fun adjustRestSec(deltaSec: Int) {
        val cur = _rest.value
        if (!cur.active) return
        val next = (remainingNow() + deltaSec * 1000L).coerceAtLeast(0L)
        if (cur.running) {
            startTicker(next)
        } else {
            restPausedRemainingMs = next
            _rest.update { it.copy(remainingMs = next) }
            if (next == 0L) onRestFinished()
        }
    }

    fun stopRest() {
        restDebounceJob?.cancel()
        restTickerJob?.cancel()
        _rest.update {
            it.copy(active = false, running = false, remainingMs = 0L, collapsed = false)
        }
    }

    fun pickRestDurationSec(sec: Int) {
        val next = sec.coerceIn(5, 60 * 30)
        settings.setRestDurationSec(next)
        _rest.update { it.copy(durationSec = next) }
        if (_rest.value.active) {
            startTicker(next * 1000L)
        }
    }

    private fun scheduleRestStart() {
        restDebounceJob?.cancel()
        restDebounceJob = viewModelScope.launch {
            delay(REST_DEBOUNCE_MS)
            startRestFromPrefs()
        }
    }

    private fun startRestFromPrefs() {
        val sec = settings.restDurationSec.value
        _rest.update { it.copy(durationSec = sec, collapsed = false) }
        startTicker(sec * 1000L)
    }

    private fun startTicker(remainingMs: Long) {
        restTickerJob?.cancel()
        val ms = remainingMs.coerceAtLeast(0L)
        if (ms == 0L) {
            _rest.update {
                it.copy(active = true, running = false, remainingMs = 0L)
            }
            onRestFinished()
            return
        }
        restEndsAtElapsed = SystemClock.elapsedRealtime() + ms
        restPausedRemainingMs = ms
        _rest.update {
            it.copy(
                active = true,
                running = true,
                remainingMs = ms,
            )
        }
        restTickerJob = viewModelScope.launch {
            while (isActive) {
                val left = remainingNow()
                if (left <= 0L) {
                    _rest.update { it.copy(running = false, remainingMs = 0L) }
                    onRestFinished()
                    break
                }
                _rest.update { it.copy(remainingMs = left) }
                delay(200L)
            }
        }
    }

    private fun remainingNow(): Long =
        if (_rest.value.running) {
            (restEndsAtElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        } else {
            restPausedRemainingMs.coerceAtLeast(0L)
        }

    private fun onRestFinished() {
        restTickerJob?.cancel()
        restPausedRemainingMs = 0L
        _rest.update {
            it.copy(
                running = false,
                remainingMs = 0L,
                finishedPulse = SystemClock.elapsedRealtime(),
            )
        }
        viewModelScope.launch {
            delay(1600L)
            if (_rest.value.active && _rest.value.remainingMs == 0L && !_rest.value.running) {
                stopRest()
            }
        }
    }

    companion object {
        private const val REST_DEBOUNCE_MS = 750L
    }
}
