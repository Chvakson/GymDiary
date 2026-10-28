package ru.arifhusnain.gymdiary.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.arifhusnain.gymdiary.data.local.AppDatabase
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

    suspend fun addEmptySet(workoutExerciseId: String, kind: LoadKind = LoadKind.BAR) {
        val existing = sets.forWorkoutExercise(workoutExerciseId)
        val last = existing.lastOrNull()
        val next = SetEntity(
            id = UUID.randomUUID().toString(),
            workoutExerciseId = workoutExerciseId,
            orderIndex = existing.size,
            weightKg = last?.weightKg ?: 0.0,
            loadKind = last?.loadKind ?: kind,
            reps = last?.reps ?: 10,
            extraReps = null,
            addedWeightKg = last?.addedWeightKg,
            note = null,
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
            val text = Notation.formatLine(lineSets)
            if (text.isBlank() && we.workoutId != currentWorkoutId) return@mapNotNull null
            HistoryLine(
                workoutId = we.workoutId,
                workoutExerciseId = we.id,
                epochDay = workout.epochDay,
                dateLabel = Dates.format(workout.epochDay),
                text = text.ifBlank { "—" },
                isCurrentWorkout = we.workoutId == currentWorkoutId,
            )
        }
    }

    companion object {
        const val INLINE_HISTORY = 3
    }
}
