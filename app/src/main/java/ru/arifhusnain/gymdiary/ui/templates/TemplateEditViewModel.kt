package ru.arifhusnain.gymdiary.ui.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.data.repository.ProgressExercise
import java.util.UUID

class TemplateEditViewModel(
    private val repository: GymRepository,
    private val templateId: String,
) : ViewModel() {
    private val _name = MutableStateFlow("")
    val name = _name.asStateFlow()

    private val _drafts = MutableStateFlow<List<TemplateExerciseEntity>>(emptyList())
    val drafts = _drafts.asStateFlow()

    val catalog = repository.observeExerciseCatalog().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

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

    fun addCatalogExercise(exercise: ProgressExercise) {
        val current = _drafts.value
        if (current.any { it.exerciseId == exercise.id }) return
        _drafts.value = current + TemplateExerciseEntity(
            id = UUID.randomUUID().toString(),
            templateId = templateId,
            exerciseId = exercise.id,
            nameSnapshot = exercise.name,
            orderIndex = current.size,
            isSuperset = false,
            partA = null,
            partB = null,
            muscleGroup = exercise.muscleGroup,
        )
    }

    /** Pair-only schema: exactly two catalog exercises → one isSuperset row (A + B). */
    fun addCatalogSuperset(partA: ProgressExercise, partB: ProgressExercise) {
        if (partA.id == partB.id) return
        val current = _drafts.value
        val title = autoSupersetTitle(partA.name, partB.name)
        _drafts.value = current + TemplateExerciseEntity(
            id = UUID.randomUUID().toString(),
            templateId = templateId,
            // New catalog id; saveTemplate → persistExerciseFromTemplate upserts it.
            exerciseId = UUID.randomUUID().toString(),
            nameSnapshot = title,
            orderIndex = current.size,
            isSuperset = true,
            partA = partA.name.trim(),
            partB = partB.name.trim(),
            muscleGroup = partA.muscleGroup,
        )
    }

    fun setSingleExercise(rowId: String, exercise: ProgressExercise) {
        val current = _drafts.value
        if (current.any { it.id != rowId && it.exerciseId == exercise.id }) return
        _drafts.value = current.map { row ->
            if (row.id != rowId || row.isSuperset) {
                row
            } else {
                row.copy(
                    exerciseId = exercise.id,
                    nameSnapshot = exercise.name,
                    muscleGroup = exercise.muscleGroup,
                    partA = null,
                    partB = null,
                )
            }
        }
    }

    fun setSupersetPartA(rowId: String, exercise: ProgressExercise) {
        _drafts.value = _drafts.value.map { row ->
            if (row.id != rowId || !row.isSuperset) {
                row
            } else {
                val oldA = row.partA.orEmpty()
                val oldB = row.partB.orEmpty()
                val newA = exercise.name.trim()
                val newAuto = autoSupersetTitle(newA, oldB)
                val title = if (shouldRefreshAutoTitle(row.nameSnapshot, oldA, oldB)) {
                    newAuto
                } else {
                    row.nameSnapshot
                }
                row.copy(
                    partA = newA,
                    nameSnapshot = title,
                    muscleGroup = exercise.muscleGroup ?: row.muscleGroup,
                )
            }
        }
    }

    fun setSupersetPartB(rowId: String, exercise: ProgressExercise) {
        _drafts.value = _drafts.value.map { row ->
            if (row.id != rowId || !row.isSuperset) {
                row
            } else {
                val oldA = row.partA.orEmpty()
                val oldB = row.partB.orEmpty()
                val newB = exercise.name.trim()
                val newAuto = autoSupersetTitle(oldA, newB)
                val title = if (shouldRefreshAutoTitle(row.nameSnapshot, oldA, oldB)) {
                    newAuto
                } else {
                    row.nameSnapshot
                }
                row.copy(
                    partB = newB,
                    nameSnapshot = title,
                )
            }
        }
    }

    fun setSupersetTitle(rowId: String, title: String) {
        _drafts.value = _drafts.value.map { row ->
            if (row.id != rowId || !row.isSuperset) row
            else row.copy(nameSnapshot = title)
        }
    }

    fun removeExercise(id: String) {
        _drafts.value = _drafts.value
            .filter { it.id != id }
            .mapIndexed { index, row -> row.copy(orderIndex = index) }
    }

    fun moveDraft(id: String, delta: Int) {
        if (delta == 0) return
        val current = _drafts.value.toMutableList()
        val from = current.indexOfFirst { it.id == id }
        val to = from + delta
        if (from < 0 || to !in current.indices) return
        moveDraftTo(from, to)
    }

    fun moveDraftTo(from: Int, to: Int) {
        if (from == to) return
        val current = _drafts.value.toMutableList()
        if (from !in current.indices || to !in current.indices) return
        val item = current.removeAt(from)
        current.add(to, item)
        _drafts.value = current.mapIndexed { index, row -> row.copy(orderIndex = index) }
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

    companion object {
        fun autoSupersetTitle(partA: String, partB: String): String {
            val a = partA.trim().ifBlank { "A" }
            val b = partB.trim().ifBlank { "B" }
            return "$a · $b"
        }

        fun shouldRefreshAutoTitle(
            currentTitle: String,
            previousPartA: String,
            previousPartB: String,
        ): Boolean {
            val title = currentTitle.trim()
            if (title.isEmpty()) return true
            val a = previousPartA.trim()
            val b = previousPartB.trim()
            val modern = autoSupersetTitle(a, b)
            val legacy = "${a.ifBlank { "A" }} и ${b.ifBlank { "B" }}"
            return title == modern || title == legacy
        }
    }
}
