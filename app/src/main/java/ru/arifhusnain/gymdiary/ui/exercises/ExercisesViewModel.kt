package ru.arifhusnain.gymdiary.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.model.WeightMode
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.data.settings.SettingsStore
import ru.arifhusnain.gymdiary.domain.MuscleGroup

class ExercisesViewModel(
    private val repository: GymRepository,
    settings: SettingsStore,
) : ViewModel() {
    val catalog = repository.observeExerciseCatalog().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
    val equipment = settings.equipment

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages = _messages.asSharedFlow()

    fun create(
        name: String,
        muscleGroup: MuscleGroup,
        defaultEquipmentId: String?,
        weightMode: WeightMode,
        doubleForVolume: Boolean,
        platformKg: Double,
    ) {
        viewModelScope.launch {
            when {
                name.trim().isEmpty() -> _messages.emit("Введите название")
                name.contains(" · ") ->
                    _messages.emit("Суперсет — только в шаблоне (два упражнения)")
                else -> {
                    val id = repository.createExercise(
                        name = name,
                        muscleGroup = muscleGroup,
                        defaultEquipmentId = defaultEquipmentId,
                        weightMode = weightMode,
                        doubleForVolume = doubleForVolume,
                        platformKg = platformKg,
                    )
                    if (id == null) _messages.emit("Не удалось сохранить")
                }
            }
        }
    }

    fun update(
        id: String,
        name: String,
        muscleGroup: MuscleGroup,
        defaultEquipmentId: String?,
        weightMode: WeightMode,
        doubleForVolume: Boolean,
        platformKg: Double,
    ) {
        viewModelScope.launch {
            when {
                name.trim().isEmpty() -> _messages.emit("Введите название")
                name.contains(" · ") ->
                    _messages.emit("Суперсет — только в шаблоне (два упражнения)")
                !repository.updateExercise(
                    id = id,
                    name = name,
                    muscleGroup = muscleGroup,
                    defaultEquipmentId = defaultEquipmentId,
                    weightMode = weightMode,
                    doubleForVolume = doubleForVolume,
                    platformKg = platformKg,
                ) -> _messages.emit("Не удалось сохранить")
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
