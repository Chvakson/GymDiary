package ru.arifhusnain.gymdiary.ui.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity
import ru.arifhusnain.gymdiary.data.repository.GymRepository

class TemplateEditViewModel(
    private val repository: GymRepository,
    templateId: String,
) : ViewModel() {
    val rows = repository.observeTemplateExercises(templateId).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    fun rename(row: TemplateExerciseEntity, name: String) {
        viewModelScope.launch { repository.renameTemplateExercise(row, name) }
    }
}
