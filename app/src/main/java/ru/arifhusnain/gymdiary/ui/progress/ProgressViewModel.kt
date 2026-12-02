package ru.arifhusnain.gymdiary.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.data.repository.ProgressSnapshot
import ru.arifhusnain.gymdiary.data.settings.SettingsStore

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(
    repository: GymRepository,
    private val settings: SettingsStore,
) : ViewModel() {
    val snapshot = repository.observeProgress().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ProgressSnapshot(0, 0, emptyList()),
    )

    private val selectedId = MutableStateFlow(settings.progressSelectedExerciseId())

    val selectedExerciseId = combine(snapshot, selectedId) { snap, id ->
        id?.takeIf { chosen -> snap.exercises.any { it.id == chosen } }
            ?: snap.exercises.firstOrNull()?.id
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val series = selectedExerciseId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList())
        else repository.observeExerciseHistory(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectExercise(id: String) {
        selectedId.value = id
        settings.setProgressSelectedExerciseId(id)
    }
}
