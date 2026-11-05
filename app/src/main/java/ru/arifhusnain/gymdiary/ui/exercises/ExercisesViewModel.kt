package ru.arifhusnain.gymdiary.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.domain.MuscleGroup

class ExercisesViewModel(
    private val repository: GymRepository,
) : ViewModel() {
    val catalog = repository.observeExerciseCatalog().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages = _messages.asSharedFlow()

    fun create(name: String, muscleGroup: MuscleGroup) {
        viewModelScope.launch {
            val id = repository.createExercise(name, muscleGroup)
            if (id == null) {
                _messages.emit("Введите название")
            }
        }
    }

    fun update(id: String, name: String, muscleGroup: MuscleGroup) {
        viewModelScope.launch {
            if (!repository.updateExercise(id, name, muscleGroup)) {
                _messages.emit("Не удалось сохранить")
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            when (repository.deleteExercise(id)) {
                GymRepository.DeleteExerciseResult.OK -> Unit
                GymRepository.DeleteExerciseResult.NOT_FOUND ->
                    _messages.emit("Упражнение не найдено")
                GymRepository.DeleteExerciseResult.IN_USE ->
                    _messages.emit("Упражнение используется в шаблоне или тренировке")
            }
        }
    }
}
