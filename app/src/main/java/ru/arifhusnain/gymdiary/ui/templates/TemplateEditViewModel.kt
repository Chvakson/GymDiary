package ru.arifhusnain.gymdiary.ui.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.domain.MuscleGroup
import java.util.UUID

class TemplateEditViewModel(
    private val repository: GymRepository,
    private val templateId: String,
) : ViewModel() {
    private val _name = MutableStateFlow("")
    val name = _name.asStateFlow()

    private val _drafts = MutableStateFlow<List<TemplateExerciseEntity>>(emptyList())
    val drafts = _drafts.asStateFlow()

    private val _saved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val saved = _saved.asSharedFlow()

    private var loadedRows = false

    init {
        viewModelScope.launch {
            _name.value = repository.getTemplate(templateId)?.name.orEmpty()
        }
        viewModelScope.launch {
            repository.observeTemplateExercises(templateId).collect { rows ->
                if (!loadedRows) {
                    _drafts.value = rows
                    loadedRows = true
                }
            }
        }
    }

    fun setName(value: String) {
        _name.value = value
    }

    fun updateDraft(row: TemplateExerciseEntity) {
        _drafts.value = _drafts.value.map { if (it.id == row.id) row else it }
    }

    fun addExercise(name: String, muscleGroup: MuscleGroup) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val current = _drafts.value
        _drafts.value = current + TemplateExerciseEntity(
            id = UUID.randomUUID().toString(),
            templateId = templateId,
            exerciseId = UUID.randomUUID().toString(),
            nameSnapshot = trimmed,
            orderIndex = current.size,
            isSuperset = false,
            partA = null,
            partB = null,
            muscleGroup = muscleGroup.name,
        )
    }

    fun removeExercise(id: String) {
        _drafts.value = _drafts.value
            .filter { it.id != id }
            .mapIndexed { index, row -> row.copy(orderIndex = index) }
    }

    fun save() {
        viewModelScope.launch {
            runCatching {
                repository.saveTemplate(templateId, _name.value, _drafts.value)
            }.onSuccess {
                _saved.emit(Unit)
            }
        }
    }
}
