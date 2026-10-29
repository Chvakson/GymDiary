package ru.arifhusnain.gymdiary.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.data.repository.WorkoutListItem
import ru.arifhusnain.gymdiary.data.repository.WorkoutSpreadsheet
import ru.arifhusnain.gymdiary.domain.Dates

enum class WorkoutSortField { DATE, WEEKDAY, NAME }

data class WorkoutListUi(
    val items: List<WorkoutListItem> = emptyList(),
    val sortField: WorkoutSortField = WorkoutSortField.DATE,
    val ascending: Boolean = false,
)

class WorkoutListViewModel(
    private val repository: GymRepository,
) : ViewModel() {
    private val sortField = MutableStateFlow(WorkoutSortField.DATE)
    private val ascending = MutableStateFlow(false)

    val ui = combine(
        repository.observeWorkoutList(),
        sortField,
        ascending,
    ) { list, field, asc ->
        val sorted = when (field) {
            WorkoutSortField.DATE -> list.sortedWith(
                compareBy<WorkoutListItem> { it.epochDay }.thenBy { it.displayName },
            )
            WorkoutSortField.WEEKDAY -> list.sortedWith(
                compareBy<WorkoutListItem> { Dates.weekdayIndex(it.epochDay) }
                    .thenBy { it.epochDay },
            )
            WorkoutSortField.NAME -> list.sortedWith(
                compareBy<WorkoutListItem> { it.displayName.lowercase() }.thenBy { it.epochDay },
            )
        }
        WorkoutListUi(
            items = if (asc) sorted else sorted.reversed(),
            sortField = field,
            ascending = asc,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        WorkoutListUi(),
    )

    val templates = repository.observeTemplates().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    fun toggleSort(field: WorkoutSortField) {
        if (sortField.value == field) {
            ascending.value = !ascending.value
        } else {
            sortField.value = field
            ascending.value = field != WorkoutSortField.DATE
        }
    }

    fun startWorkout(templateId: String, epochDay: Long, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.startWorkout(templateId, epochDay)
            onCreated(id)
        }
    }

    fun deleteWorkout(id: String) {
        viewModelScope.launch { repository.deleteWorkout(id) }
    }

    fun createTemplate(name: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val id = repository.createTemplate(name)
            onCreated(id)
        }
    }

    fun deleteTemplate(id: String) {
        viewModelScope.launch { repository.deleteTemplate(id) }
    }

    fun exportExcel(
        fromDay: Long,
        toDay: Long,
        onResult: (WorkoutSpreadsheet?) -> Unit,
    ) {
        viewModelScope.launch {
            onResult(repository.buildWorkoutSpreadsheet(fromDay, toDay))
        }
    }
}
