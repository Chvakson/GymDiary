package ru.arifhusnain.gymdiary.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.arifhusnain.gymdiary.data.local.AppDatabase
import ru.arifhusnain.gymdiary.data.local.entity.ExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutExerciseEntity
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WorkoutStatus
import ru.arifhusnain.gymdiary.domain.Dates
import ru.arifhusnain.gymdiary.domain.Notation
import java.util.UUID

data class WorkoutListItem(
    val id: String,
    val epochDay: Long,
    val dateLabel: String,
    val weekdayLabel: String,
    val templateName: String,
    val displayName: String,
    val status: WorkoutStatus,
)

data class HistoryLine(
    val workoutId: String,
    val workoutExerciseId: String,
    val epochDay: Long,
    val dateLabel: String,
    val text: String,
    val setLines: List<String>,
    val isCurrentWorkout: Boolean,
)

data class ExerciseCard(
    val workoutExercise: WorkoutExerciseEntity,
    val currentSets: List<SetEntity>,
    val currentLine: String,
    val stackedHistory: List<HistoryLine>,
    val fullHistory: List<HistoryLine>,
)

data class WorkoutDetail(
    val workout: WorkoutEntity,
    val dateLabel: String,
    val title: String,
    val exercises: List<ExerciseCard>,
)

data class TemplateCount(
    val name: String,
    val count: Int,
)

data class WeightPoint(
    val epochDay: Long,
    val dateLabel: String,
    val kg: Double,
)

data class ProgressExercise(
    val id: String,
    val name: String,
)

data class ProgressSnapshot(
    val workoutCount: Int,
    val doneCount: Int,
    val byTemplate: List<TemplateCount>,
    val exercises: List<ProgressExercise>,
)

class GymRepository(private val db: AppDatabase) {
    private val workouts = db.workoutDao()
    private val workoutExercises = db.workoutExerciseDao()
    private val sets = db.setDao()
    private val templates = db.templateDao()
    private val templateExercises = db.templateExerciseDao()
    private val exerciseDao = db.exerciseDao()

    fun observeTemplates(): Flow<List<TemplateEntity>> = templates.observeAll()

    fun observeTemplateExercises(templateId: String): Flow<List<TemplateExerciseEntity>> =
        templateExercises.observeForTemplate(templateId)

    suspend fun getTemplate(id: String): TemplateEntity? = templates.get(id)

    fun observeWorkoutList(): Flow<List<WorkoutListItem>> =
        workouts.observeAll().map { list ->
            list.map {
                WorkoutListItem(
                    id = it.id,
                    epochDay = it.epochDay,
                    dateLabel = Dates.format(it.epochDay),
                    weekdayLabel = Dates.weekdayShort(it.epochDay),
                    templateName = it.templateNameSnapshot,
                    displayName = Notation.displayTemplateName(it.templateNameSnapshot),
                    status = it.status,
                )
            }
        }

    fun observeWorkoutDetail(workoutId: String): Flow<WorkoutDetail?> {
        val currentFlow = combine(
            workouts.observe(workoutId),
            workoutExercises.observeForWorkout(workoutId),
            sets.observeForWorkout(workoutId),
        ) { workout, weList, currentSets -> Triple(workout, weList, currentSets) }
        val catalogFlow = combine(
            workouts.observeAll(),
            workoutExercises.observeAll(),
            sets.observeAll(),
        ) { allWorkouts, allWe, allSets -> Triple(allWorkouts, allWe, allSets) }
        return combine(currentFlow, catalogFlow) { current, catalog ->
            val workout = current.first
            val weList = current.second
            val currentSets = current.third
            val allWorkouts = catalog.first
            val allWe = catalog.second
            val allSets = catalog.third
            workout ?: return@combine null
            val workoutById = allWorkouts.associateBy { it.id }
            val setsByWe = allSets.groupBy { it.workoutExerciseId }
            val currentByWe = currentSets.groupBy { it.workoutExerciseId }
            val cards = weList.map { we ->
                val mine = currentByWe[we.id].orEmpty().sortedBy { it.orderIndex }
                val history = historyFor(
                    exerciseId = we.exerciseId,
                    currentWorkoutId = workoutId,
                    allWe = allWe,
                    workoutById = workoutById,
                    setsByWe = setsByWe,
                )
                ExerciseCard(
                    workoutExercise = we,
                    currentSets = mine,
                    currentLine = Notation.formatLine(mine),
                    stackedHistory = history.takeLast(INLINE_HISTORY),
                    fullHistory = history,
                )
            }
            WorkoutDetail(
                workout = workout,
                dateLabel = Dates.format(workout.epochDay),
                title = "${Dates.format(workout.epochDay)} ${Notation.displayTemplateName(workout.templateNameSnapshot)}",
                exercises = cards,
            )
        }
    }

    suspend fun startWorkout(templateId: String, epochDay: Long = Dates.todayEpochDay()): String {
        val template = templates.get(templateId) ?: error("Нет шаблона")
        val rows = templateExercises.forTemplate(templateId)
        val workoutId = UUID.randomUUID().toString()
        workouts.insert(
            WorkoutEntity(
                id = workoutId,
                epochDay = epochDay,
                templateId = template.id,
                templateNameSnapshot = template.name,
                status = WorkoutStatus.DRAFT,
                notes = null,
                startedAtMillis = System.currentTimeMillis(),
                finishedAtMillis = null,
            ),
        )
        workoutExercises.insertAll(
            rows.map { te ->
                WorkoutExerciseEntity(
                    id = UUID.randomUUID().toString(),
                    workoutId = workoutId,
                    exerciseId = te.exerciseId,
                    nameSnapshot = te.nameSnapshot,
                    orderIndex = te.orderIndex,
                    isDone = false,
                    notes = null,
                    isSuperset = te.isSuperset,
                    partA = te.partA,
                    partB = te.partB,
                )
            },
        )
        return workoutId
    }

    suspend fun setDone(workoutExerciseId: String, done: Boolean) {
        val we = workoutExercises.get(workoutExerciseId) ?: return
        workoutExercises.update(we.copy(isDone = done))
    }

    suspend fun setExerciseNote(workoutExerciseId: String, note: String?) {
        val we = workoutExercises.get(workoutExerciseId) ?: return
        workoutExercises.update(we.copy(notes = note?.trim()?.ifBlank { null }))
    }

    suspend fun replaceSets(workoutExerciseId: String, newSets: List<SetEntity>) {
        sets.replaceForWorkoutExercise(
            workoutExerciseId,
            newSets.mapIndexed { index, set -> set.copy(orderIndex = index) },
        )
    }

    suspend fun getSets(workoutExerciseId: String): List<SetEntity> =
        sets.forWorkoutExercise(workoutExerciseId)

    suspend fun copyLastSession(workoutExerciseId: String): Boolean {
        val we = workoutExercises.get(workoutExerciseId) ?: return false
        val history = workoutExercises.historyForExercise(we.exerciseId)
        val previous = history.asReversed().firstOrNull { candidate ->
            candidate.workoutId != we.workoutId &&
                sets.forWorkoutExercise(candidate.id).isNotEmpty()
        } ?: return false
        val copied = sets.forWorkoutExercise(previous.id).map {
            it.copy(
                id = UUID.randomUUID().toString(),
                workoutExerciseId = workoutExerciseId,
            )
        }
        replaceSets(workoutExerciseId, copied)
        return copied.isNotEmpty()
    }

    suspend fun addEmptySet(workoutExerciseId: String) {
        val existing = sets.forWorkoutExercise(workoutExerciseId)
        val last = existing.lastOrNull()
        val superset = workoutExercises.get(workoutExerciseId)?.isSuperset == true
        val resolvedKind = last?.loadKind ?: LoadKind.MACHINE
        val added = last?.addedWeightKg
        val attachKg = last?.barKg
        val next = SetEntity(
            id = UUID.randomUUID().toString(),
            workoutExerciseId = workoutExerciseId,
            orderIndex = existing.size,
            weightKg = last?.weightKg ?: 0.0,
            loadKind = resolvedKind,
            reps = last?.reps ?: 10,
            extraReps = null,
            addedWeightKg = added,
            note = null,
            barKg = attachKg,
            equipmentId = last?.equipmentId,
            bWeightKg = last?.bWeightKg ?: if (superset) 0.0 else null,
            bLoadKind = last?.bLoadKind ?: if (superset) LoadKind.MACHINE else null,
            bReps = last?.bReps ?: if (superset) 10 else null,
            bBarKg = last?.bBarKg,
            bEquipmentId = last?.bEquipmentId,
        )
        replaceSets(workoutExerciseId, existing + next)
    }

    suspend fun updateSet(updated: SetEntity) {
        val existing = sets.forWorkoutExercise(updated.workoutExerciseId)
        replaceSets(
            updated.workoutExerciseId,
            existing.map { if (it.id == updated.id) updated else it },
        )
    }

    suspend fun deleteSet(set: SetEntity) {
        val existing = sets.forWorkoutExercise(set.workoutExerciseId)
        replaceSets(set.workoutExerciseId, existing.filter { it.id != set.id })
    }

    suspend fun finishWorkout(workoutId: String) {
        val workout = workouts.get(workoutId) ?: return
        workouts.update(
            workout.copy(
                status = WorkoutStatus.DONE,
                finishedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun reopenWorkout(workoutId: String) {
        val workout = workouts.get(workoutId) ?: return
        workouts.update(workout.copy(status = WorkoutStatus.DRAFT, finishedAtMillis = null))
    }

    suspend fun deleteWorkout(workoutId: String) {
        workouts.delete(workoutId)
    }

    suspend fun renameTemplateExercise(row: TemplateExerciseEntity, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        templateExercises.update(row.copy(nameSnapshot = trimmed))
        val exercise = exerciseDao.get(row.exerciseId) ?: return
        exerciseDao.update(exercise.copy(name = trimmed))
    }

    suspend fun updateTemplateExercise(row: TemplateExerciseEntity) {
        templateExercises.update(row)
        persistExerciseFromTemplate(row)
    }

    suspend fun createTemplate(name: String): String {
        val trimmed = name.trim().ifBlank { "Новый шаблон" }
        val id = UUID.randomUUID().toString()
        val order = (templates.maxSortOrder() ?: -1) + 1
        templates.insert(
            TemplateEntity(
                id = id,
                name = trimmed,
                sortOrder = order,
                typicalWeekdaysHint = null,
            ),
        )
        return id
    }

    suspend fun saveTemplate(
        templateId: String,
        name: String,
        rows: List<TemplateExerciseEntity>,
    ) {
        val template = templates.get(templateId) ?: return
        val trimmed = name.trim().ifBlank { template.name }
        templates.update(template.copy(name = trimmed))
        val ordered = rows.mapIndexed { index, row ->
            row.copy(
                templateId = templateId,
                orderIndex = index,
                nameSnapshot = row.nameSnapshot.trim(),
            )
        }
        templateExercises.deleteForTemplate(templateId)
        if (ordered.isNotEmpty()) {
            templateExercises.upsertAll(ordered)
        }
        for (row in ordered) {
            persistExerciseFromTemplate(row)
        }
    }

    fun observeProgress(): Flow<ProgressSnapshot> =
        combine(
            workouts.observeAll(),
            workoutExercises.observeAll(),
        ) { allWorkouts, allWe ->
            val byTemplate = allWorkouts
                .groupingBy { it.templateNameSnapshot }
                .eachCount()
                .map { TemplateCount(Notation.displayTemplateName(it.key), it.value) }
                .sortedByDescending { it.count }
            val exercises = allWe
                .sortedBy { it.orderIndex }
                .distinctBy { it.exerciseId }
                .map { ProgressExercise(it.exerciseId, it.nameSnapshot) }
                .sortedBy { it.name.lowercase() }
            ProgressSnapshot(
                workoutCount = allWorkouts.size,
                doneCount = allWorkouts.count { it.status == WorkoutStatus.DONE },
                byTemplate = byTemplate,
                exercises = exercises,
            )
        }

    fun observeWeightHistory(exerciseId: String): Flow<List<WeightPoint>> =
        combine(
            workouts.observeAll(),
            workoutExercises.observeAll(),
            sets.observeAll(),
        ) { allWorkouts, allWe, allSets ->
            val workoutById = allWorkouts.associateBy { it.id }
            val setsByWe = allSets.groupBy { it.workoutExerciseId }
            allWe
                .filter { it.exerciseId == exerciseId }
                .mapNotNull { we ->
                    val workout = workoutById[we.workoutId] ?: return@mapNotNull null
                    val maxKg = setsByWe[we.id].orEmpty().maxOfOrNull { set ->
                        maxOf(set.weightKg, set.bWeightKg ?: 0.0)
                    } ?: return@mapNotNull null
                    if (maxKg <= 0.0) return@mapNotNull null
                    WeightPoint(
                        epochDay = workout.epochDay,
                        dateLabel = Dates.format(workout.epochDay),
                        kg = maxKg,
                    )
                }
                .sortedBy { it.epochDay }
        }

    private suspend fun persistExerciseFromTemplate(row: TemplateExerciseEntity) {
        workoutExercises.applySuperset(
            row.exerciseId,
            row.isSuperset,
            row.partA,
            row.partB,
            row.nameSnapshot.trim(),
        )
        val existing = exerciseDao.get(row.exerciseId)
        val name = row.nameSnapshot.trim()
        if (existing == null) {
            exerciseDao.insertAll(listOf(ExerciseEntity(row.exerciseId, name)))
        } else if (name.isNotBlank() && existing.name != name) {
            exerciseDao.update(existing.copy(name = name))
        }
    }

    private fun historyFor(
        exerciseId: String,
        currentWorkoutId: String,
        allWe: List<WorkoutExerciseEntity>,
        workoutById: Map<String, WorkoutEntity>,
        setsByWe: Map<String, List<SetEntity>>,
    ): List<HistoryLine> {
        val rows = allWe
            .filter { it.exerciseId == exerciseId }
            .mapNotNull { we ->
                val workout = workoutById[we.workoutId] ?: return@mapNotNull null
                we to workout
            }
            .sortedWith(compareBy({ it.second.epochDay }, { it.second.startedAtMillis }))
        return rows.mapNotNull { (we, workout) ->
            val lineSets = setsByWe[we.id].orEmpty().sortedBy { it.orderIndex }
            val setLines = Notation.formatSetLines(lineSets)
            if (setLines.isEmpty() && we.workoutId != currentWorkoutId) return@mapNotNull null
            HistoryLine(
                workoutId = we.workoutId,
                workoutExerciseId = we.id,
                epochDay = workout.epochDay,
                dateLabel = Dates.format(workout.epochDay),
                text = setLines.joinToString("\n").ifBlank { "—" },
                setLines = setLines.ifEmpty { listOf("—") },
                isCurrentWorkout = we.workoutId == currentWorkoutId,
            )
        }
    }

    companion object {
        const val INLINE_HISTORY = 3
    }
}
