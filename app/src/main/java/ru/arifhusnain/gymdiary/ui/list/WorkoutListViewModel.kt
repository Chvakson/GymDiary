package ru.arifhusnain.gymdiary.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.repository.GymRepository

class WorkoutListViewModel(
    private val repository: GymRepository,
) : ViewModel() {
    val workouts = repository.observeWorkoutList().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
    val templates = repository.observeTemplates().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    fun startWorkout(templateId: String, epochDay: Long, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.startWorkout(templateId, epochDay)
            onCreated(id)
        }
    }

    fun deleteWorkout(id: String) {
        viewModelScope.launch { repository.deleteWorkout(id) }
    }
}
