package ru.arifhusnain.gymdiary.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.arifhusnain.gymdiary.data.backup.BackupImportMode
import ru.arifhusnain.gymdiary.data.backup.GymBackupJson
import ru.arifhusnain.gymdiary.data.backup.SettingsBackup
import ru.arifhusnain.gymdiary.data.backup.TemplatesBackup
import ru.arifhusnain.gymdiary.data.backup.WorkoutsBackup
import ru.arifhusnain.gymdiary.data.exporting.ExcelSpreadsheet
import ru.arifhusnain.gymdiary.data.local.AppDatabase
import ru.arifhusnain.gymdiary.data.local.entity.ExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutExerciseEntity
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WorkoutStatus
import ru.arifhusnain.gymdiary.domain.Dates
import ru.arifhusnain.gymdiary.domain.MuscleGroup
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
    val comment: String? = null,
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

data class ProgressPoint(
    val epochDay: Long,
    val dateLabel: String,
    val weekdayLabel: String,
    val maxKg: Double,
    val repsAtMax: Int,
    val totalReps: Int,
    val volumeKg: Double,
    val setCount: Int,
    val setLines: List<String>,
)

data class ProgressExercise(
    val id: String,
    val name: String,
    val muscleGroup: String? = null,
    val defaultEquipmentId: String? = null,
)

data class ProgressSnapshot(
    val workoutCount: Int,
    val doneCount: Int,
    val exercises: List<ProgressExercise>,
)

data class WorkoutSpreadsheet(
    val xml: String,
    val fileName: String,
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
                warmupNote = null,
                cooldownNote = null,
                warmupElapsedMs = 0L,
                cooldownElapsedMs = 0L,
                warmupFirstPlayAtMillis = null,
                warmupLastStopAtMillis = null,
                cooldownFirstPlayAtMillis = null,
                cooldownLastStopAtMillis = null,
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
                    muscleGroup = te.muscleGroup,
                )
            },
        )
        return workoutId
    }

    fun observeExerciseCatalog(): Flow<List<ProgressExercise>> =
        exerciseDao.observeAll().map { rows ->
            rows
                .asSequence()
                // Supersets live only on template/workout blocks — not in the Exercises catalog.
                .filterNot { Notation.isCombinedCatalogName(it.name) }
                .map {
                    ProgressExercise(
                        id = it.id,
                        name = it.name,
                        muscleGroup = it.muscleGroup ?: MuscleGroup.OTHER.name,
                        defaultEquipmentId = it.defaultEquipmentId,
                    )
                }
                .sortedBy { it.name.lowercase() }
                .toList()
        }

    enum class DeleteExerciseResult { OK, NOT_FOUND, IN_USE }

    suspend fun createExercise(
        name: String,
        muscleGroup: MuscleGroup,
        defaultEquipmentId: String? = null,
    ): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        // Combined «A · B» titles are template/workout supersets, not catalog items.
        if (Notation.isCombinedCatalogName(trimmed)) return null
        val id = UUID.randomUUID().toString()
        exerciseDao.upsertPreserveFk(
            id,
            trimmed,
            muscleGroup.name,
            defaultEquipmentId?.takeIf { it.isNotBlank() },
        )
        return id
    }

    suspend fun updateExercise(
        id: String,
        name: String,
        muscleGroup: MuscleGroup,
        defaultEquipmentId: String? = null,
    ): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        if (Notation.isCombinedCatalogName(trimmed)) return false
        if (exerciseDao.get(id) == null) return false
        val group = muscleGroup.name
        val eq = defaultEquipmentId?.takeIf { it.isNotBlank() }
        // Full replace so clearing default equipment sticks (COALESCE upsert would keep old).
        exerciseDao.update(
            ExerciseEntity(
                id = id,
                name = trimmed,
                muscleGroup = group,
                defaultEquipmentId = eq,
            ),
        )
        templateExercises.syncExerciseMeta(id, trimmed, group)
        workoutExercises.syncExerciseMeta(id, trimmed, group)
        return true
    }

    suspend fun deleteExercise(id: String): DeleteExerciseResult {
        if (exerciseDao.get(id) == null) return DeleteExerciseResult.NOT_FOUND
        val used = templateExercises.countByExercise(id) > 0 ||
            workoutExercises.countByExercise(id) > 0
        if (used) return DeleteExerciseResult.IN_USE
        exerciseDao.deleteById(id)
        return DeleteExerciseResult.OK
    }

    /** Adds a catalog exercise to a workout. Skips if already present. */
    suspend fun addCatalogExerciseToWorkout(workoutId: String, exerciseId: String): String? {
        if (workouts.get(workoutId) == null) return null
        val exercise = exerciseDao.get(exerciseId) ?: return null
        // Combined «A · B» rows are not pickable catalog exercises.
        if (Notation.isCombinedCatalogName(exercise.name)) return null
        val onWorkout = workoutExercises.forWorkout(workoutId)
        onWorkout.find { it.exerciseId == exerciseId }?.let { return it.id }
        val group = exercise.muscleGroup ?: MuscleGroup.OTHER.name
        val (isSuperset, partA, partB) = resolveSupersetMeta(exerciseId, exercise.name)
        val weId = UUID.randomUUID().toString()
        val order = (onWorkout.maxOfOrNull { it.orderIndex } ?: -1) + 1
        workoutExercises.insertAll(
            listOf(
                WorkoutExerciseEntity(
                    id = weId,
                    workoutId = workoutId,
                    exerciseId = exerciseId,
                    nameSnapshot = exercise.name,
                    orderIndex = order,
                    isDone = false,
                    notes = null,
                    isSuperset = isSuperset,
                    partA = partA,
                    partB = partB,
                    muscleGroup = group,
                ),
            ),
        )
        return weId
    }

    /**
     * Removes one movement block from this workout only (sets cascade).
     * Does not delete the catalog exercise or history on other workouts.
     */
    suspend fun removeExerciseFromWorkout(workoutExerciseId: String) {
        val we = workoutExercises.get(workoutExerciseId) ?: return
        workoutExercises.deleteById(workoutExerciseId)
        forEachWorkoutOrder(we.workoutId)
    }

    /** Moves one block up (−1) or down (+1) within the workout and persists orderIndex. */
    suspend fun moveWorkoutExercise(workoutId: String, workoutExerciseId: String, delta: Int) {
        if (delta == 0) return
        val list = workoutExercises.forWorkout(workoutId).sortedBy { it.orderIndex }.toMutableList()
        val from = list.indexOfFirst { it.id == workoutExerciseId }
        val to = from + delta
        if (from < 0 || to !in list.indices) return
        val item = list.removeAt(from)
        list.add(to, item)
        reorderWorkoutExercises(workoutId, list.map { it.id })
    }

    /** Persists exercise/superset block order for a workout. */
    suspend fun reorderWorkoutExercises(workoutId: String, orderedIds: List<String>) {
        if (orderedIds.isEmpty()) return
        orderedIds.forEachIndexed { index, id ->
            val we = workoutExercises.get(id) ?: return@forEachIndexed
            if (we.workoutId == workoutId && we.orderIndex != index) {
                workoutExercises.update(we.copy(orderIndex = index))
            }
        }
        // Any rows missing from orderedIds keep relative tail order after the moved set.
        val known = orderedIds.toSet()
        var next = orderedIds.size
        workoutExercises.forWorkout(workoutId)
            .filter { it.id !in known }
            .sortedBy { it.orderIndex }
            .forEach { row ->
                if (row.orderIndex != next) {
                    workoutExercises.update(row.copy(orderIndex = next))
                }
                next++
            }
    }

    private suspend fun forEachWorkoutOrder(workoutId: String) {
        workoutExercises.forWorkout(workoutId).forEachIndexed { index, row ->
            if (row.orderIndex != index) {
                workoutExercises.update(row.copy(orderIndex = index))
            }
        }
    }

    /**
     * Prefer template / prior workout-exercise flags; fall back to «A · B» name split
     * for combined catalog rows created from template supersets.
     */
    private suspend fun resolveSupersetMeta(
        exerciseId: String,
        name: String,
    ): Triple<Boolean, String?, String?> {
        templateExercises.findSupersetByExerciseId(exerciseId)?.let { te ->
            return Triple(true, te.partA, te.partB)
        }
        workoutExercises.findSupersetByExerciseId(exerciseId)?.let { we ->
            return Triple(true, we.partA, we.partB)
        }
        fun splitParts(sep: String): Pair<String, String>? {
            val parts = name.split(sep, limit = 2).map { it.trim() }
            return if (parts.size == 2 && parts[0].isNotEmpty() && parts[1].isNotEmpty()) {
                parts[0] to parts[1]
            } else {
                null
            }
        }
        splitParts(" · ")?.let { (a, b) -> return Triple(true, a, b) }
        splitParts(" и ")?.let { (a, b) -> return Triple(true, a, b) }
        return Triple(false, null, null)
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

    /**
     * Adds an empty set. Copies equipment from the first set in this workout exercise
     * when present (remember-within-exercise). Otherwise prefills from catalog
     * [ExerciseEntity.defaultEquipmentId] for part A and, for supersets, part B
     * (resolved via workout exercise id and/or partA/partB names).
     */
    suspend fun addEmptySet(
        workoutExerciseId: String,
        equipment: List<EquipmentPreset> = emptyList(),
    ) {
        val existing = sets.forWorkoutExercise(workoutExerciseId)
        val first = existing.minByOrNull { it.orderIndex }
        val we = workoutExercises.get(workoutExerciseId)
        val superset = we?.isSuperset == true
        val seed = if (first != null) {
            first
        } else {
            val aPreset = resolveDefaultEquipmentPreset(
                preferredExerciseId = we?.exerciseId,
                partName = if (superset) we?.partA else null,
                excludeExerciseId = if (superset) we?.exerciseId else null,
                equipment = equipment,
            )
            val bPreset = if (superset) {
                resolveDefaultEquipmentPreset(
                    preferredExerciseId = null,
                    partName = we?.partB,
                    excludeExerciseId = we?.exerciseId,
                    equipment = equipment,
                )
            } else {
                null
            }
            setSeedFromPresets(aPreset, bPreset, forSuperset = superset)
        }
        val next = SetEntity(
            id = UUID.randomUUID().toString(),
            workoutExerciseId = workoutExerciseId,
            orderIndex = existing.size,
            weightKg = 0.0,
            loadKind = seed?.loadKind ?: LoadKind.MACHINE,
            reps = 0,
            extraReps = null,
            addedWeightKg = null,
            note = null,
            barKg = seed?.barKg,
            equipmentId = seed?.equipmentId,
            bWeightKg = if (superset) 0.0 else null,
            bLoadKind = if (superset) (seed?.bLoadKind ?: LoadKind.MACHINE) else null,
            bReps = if (superset) 0 else null,
            bBarKg = if (superset) seed?.bBarKg else null,
            bEquipmentId = if (superset) seed?.bEquipmentId else null,
        )
        replaceSets(workoutExerciseId, existing + next)
    }

    /**
     * Prefers [preferredExerciseId]'s default; otherwise looks up a catalog exercise by
     * [partName] (used for template supersets that store A/B names on a combined row).
     */
    private suspend fun resolveDefaultEquipmentPreset(
        preferredExerciseId: String?,
        partName: String?,
        excludeExerciseId: String?,
        equipment: List<EquipmentPreset>,
    ): EquipmentPreset? {
        preferredExerciseId
            ?.let { exerciseDao.get(it)?.defaultEquipmentId }
            ?.let { id -> equipment.find { it.id == id } }
            ?.let { return it }

        val name = partName?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val match = exerciseDao.getAll()
            .filter { it.name.equals(name, ignoreCase = true) }
            .filter { excludeExerciseId == null || it.id != excludeExerciseId }
            .firstOrNull { it.defaultEquipmentId != null }
            ?: return null
        val defId = match.defaultEquipmentId ?: return null
        return equipment.find { it.id == defId }
    }

    private fun setSeedFromPresets(
        a: EquipmentPreset?,
        b: EquipmentPreset?,
        forSuperset: Boolean,
    ): SetEntity? {
        if (a == null && b == null) return null
        val aSeed = a?.let { setSeedFromPreset(it) }
        val bSeed = b?.let { setSeedFromPreset(it) }
        return SetEntity(
            id = "",
            workoutExerciseId = "",
            orderIndex = 0,
            weightKg = 0.0,
            loadKind = aSeed?.loadKind ?: LoadKind.MACHINE,
            reps = 0,
            extraReps = null,
            addedWeightKg = null,
            note = null,
            barKg = aSeed?.barKg,
            equipmentId = aSeed?.equipmentId,
            bWeightKg = if (forSuperset) 0.0 else null,
            bLoadKind = if (forSuperset) (bSeed?.loadKind ?: LoadKind.MACHINE) else null,
            bReps = if (forSuperset) 0 else null,
            bBarKg = if (forSuperset) bSeed?.barKg else null,
            bEquipmentId = if (forSuperset) bSeed?.equipmentId else null,
        )
    }

    private fun setSeedFromPreset(preset: EquipmentPreset): SetEntity {
        val (loadKind, barKg) = when (preset.kind) {
            EquipmentKind.BAR -> LoadKind.BAR to preset.kg
            EquipmentKind.OTHER -> {
                val kind = if (preset.pair) LoadKind.PAIR_DUMBBELLS else LoadKind.MACHINE
                kind to null
            }
        }
        return SetEntity(
            id = "",
            workoutExerciseId = "",
            orderIndex = 0,
            weightKg = 0.0,
            loadKind = loadKind,
            reps = 0,
            extraReps = null,
            addedWeightKg = null,
            note = null,
            barKg = barKg,
            equipmentId = preset.id,
        )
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

    suspend fun setWarmupNote(workoutId: String, note: String?) {
        val workout = workouts.get(workoutId) ?: return
        workouts.update(workout.copy(warmupNote = note?.trim()?.ifBlank { null }))
    }

    suspend fun setCooldownNote(workoutId: String, note: String?) {
        val workout = workouts.get(workoutId) ?: return
        workouts.update(workout.copy(cooldownNote = note?.trim()?.ifBlank { null }))
    }

    suspend fun setWarmupElapsedMs(workoutId: String, elapsedMs: Long) {
        val workout = workouts.get(workoutId) ?: return
        workouts.update(workout.copy(warmupElapsedMs = elapsedMs.coerceAtLeast(0L)))
    }

    suspend fun setCooldownElapsedMs(workoutId: String, elapsedMs: Long) {
        val workout = workouts.get(workoutId) ?: return
        workouts.update(workout.copy(cooldownElapsedMs = elapsedMs.coerceAtLeast(0L)))
    }

    /** Records first Play stamp if missing. */
    suspend fun markWarmupPlay(workoutId: String) {
        val workout = workouts.get(workoutId) ?: return
        if (workout.warmupFirstPlayAtMillis != null) return
        workouts.update(workout.copy(warmupFirstPlayAtMillis = System.currentTimeMillis()))
    }

    /** Persists elapsed and last Stop stamp. */
    suspend fun markWarmupStop(workoutId: String, elapsedMs: Long) {
        val workout = workouts.get(workoutId) ?: return
        workouts.update(
            workout.copy(
                warmupElapsedMs = elapsedMs.coerceAtLeast(0L),
                warmupLastStopAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun markCooldownPlay(workoutId: String) {
        val workout = workouts.get(workoutId) ?: return
        if (workout.cooldownFirstPlayAtMillis != null) return
        workouts.update(workout.copy(cooldownFirstPlayAtMillis = System.currentTimeMillis()))
    }

    suspend fun markCooldownStop(workoutId: String, elapsedMs: Long) {
        val workout = workouts.get(workoutId) ?: return
        workouts.update(
            workout.copy(
                cooldownElapsedMs = elapsedMs.coerceAtLeast(0L),
                cooldownLastStopAtMillis = System.currentTimeMillis(),
            ),
        )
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

    suspend fun deleteTemplate(templateId: String) {
        templateExercises.deleteForTemplate(templateId)
        workouts.unlinkTemplate(templateId)
        templates.delete(templateId)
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
        // exercises FK must exist before template_exercises upsert
        for (row in ordered) {
            persistExerciseFromTemplate(row)
        }
        templateExercises.deleteForTemplate(templateId)
        if (ordered.isNotEmpty()) {
            templateExercises.upsertAll(ordered)
        }
    }

    fun observeProgress(): Flow<ProgressSnapshot> =
        combine(
            workouts.observeAll(),
            workoutExercises.observeAll(),
            exerciseDao.observeAll(),
        ) { allWorkouts, allWe, catalogRows ->
            val catalog = catalogRows.filterNot { Notation.isCombinedCatalogName(it.name) }
            val byName = catalog.associateBy { it.name.trim().lowercase() }
            val activeIds = linkedSetOf<String>()
            for (we in allWe) {
                val parts = resolveProgressParts(we)
                if (parts != null) {
                    // Attribute A/B sides to real catalog exercises by name.
                    parts.first.lowercase().let { byName[it]?.id }?.let(activeIds::add)
                    parts.second.lowercase().let { byName[it]?.id }?.let(activeIds::add)
                } else {
                    activeIds.add(we.exerciseId)
                }
            }
            val muscleByExercise = allWe
                .filter { resolveProgressParts(it) == null }
                .groupBy { it.exerciseId }
                .mapValues { (_, rows) -> rows.mapNotNull { it.muscleGroup }.lastOrNull() }
            val exercises = catalog
                .filter { it.id in activeIds }
                .map {
                    ProgressExercise(
                        id = it.id,
                        name = it.name,
                        muscleGroup = muscleByExercise[it.id] ?: it.muscleGroup,
                        defaultEquipmentId = it.defaultEquipmentId,
                    )
                }
                .sortedBy { it.name.lowercase() }
            ProgressSnapshot(
                workoutCount = allWorkouts.size,
                doneCount = allWorkouts.count { it.status == WorkoutStatus.DONE },
                exercises = exercises,
            )
        }

    fun observeExerciseHistory(exerciseId: String): Flow<List<ProgressPoint>> =
        combine(
            workouts.observeAll(),
            workoutExercises.observeAll(),
            sets.observeAll(),
            exerciseDao.observeAll(),
        ) { allWorkouts, allWe, allSets, catalogRows ->
            val targetName = catalogRows.find { it.id == exerciseId }?.name?.trim().orEmpty()
            if (targetName.isEmpty() || Notation.isCombinedCatalogName(targetName)) {
                return@combine emptyList()
            }
            val workoutById = allWorkouts.associateBy { it.id }
            val setsByWe = allSets.groupBy { it.workoutExerciseId }
            allWe
                .mapNotNull { we ->
                    val workout = workoutById[we.workoutId] ?: return@mapNotNull null
                    val lineSets = setsByWe[we.id].orEmpty().sortedBy { it.orderIndex }
                    if (lineSets.isEmpty()) return@mapNotNull null
                    val parts = resolveProgressParts(we)
                    val side = when {
                        parts == null && we.exerciseId == exerciseId -> ProgressSide.FULL
                        parts != null &&
                            parts.first.equals(targetName, ignoreCase = true) -> ProgressSide.A
                        parts != null &&
                            parts.second.equals(targetName, ignoreCase = true) -> ProgressSide.B
                        else -> return@mapNotNull null
                    }
                    progressPointFromSets(workout, lineSets, side)
                }
                .groupBy { it.epochDay }
                .map { (_, dayPoints) -> mergeProgressPoints(dayPoints) }
                .sortedBy { it.epochDay }
        }

    suspend fun exportWorkoutsBackupJson(settings: SettingsBackup): String {
        val allWe = workoutExercises.getAll()
        val exercises = exerciseDao.getAll()
        val backup = WorkoutsBackup(
            version = WorkoutsBackup.CURRENT_VERSION,
            exportedAtMillis = System.currentTimeMillis(),
            exercises = exercises,
            workouts = workouts.getAll(),
            workoutExercises = allWe,
            sets = sets.getAll(),
            settings = settings,
        )
        return GymBackupJson.encodeWorkouts(backup)
    }

    suspend fun exportTemplatesBackupJson(): String {
        val allTe = templateExercises.getAll()
        val exercises = exerciseDao.getAll()
        val backup = TemplatesBackup(
            version = TemplatesBackup.CURRENT_VERSION,
            exportedAtMillis = System.currentTimeMillis(),
            exercises = exercises,
            templates = templates.getAll(),
            templateExercises = allTe,
        )
        return GymBackupJson.encodeTemplates(backup)
    }

    suspend fun importWorkoutsBackupJson(
        raw: String,
        mode: BackupImportMode,
    ): SettingsBackup {
        val backup = GymBackupJson.decodeWorkouts(raw)
        db.withTransaction {
            if (mode == BackupImportMode.REPLACE) {
                sets.deleteAll()
                workoutExercises.deleteAll()
                workouts.deleteAll()
            }
            ensureExercisesForImport(
                backup.exercises,
                backup.workoutExercises.map {
                    Triple(it.exerciseId, it.nameSnapshot, it.muscleGroup)
                },
            )
            val knownTemplateIds = templates.getAll().map { it.id }.toSet()
            val safeWorkouts = backup.workouts.map { w ->
                if (w.templateId != null && w.templateId !in knownTemplateIds) {
                    w.copy(templateId = null)
                } else {
                    w
                }
            }
            if (safeWorkouts.isNotEmpty()) workouts.insertAll(safeWorkouts)
            if (backup.workoutExercises.isNotEmpty()) {
                workoutExercises.insertAll(backup.workoutExercises)
            }
            if (backup.sets.isNotEmpty()) sets.insertAll(backup.sets)
        }
        return backup.settings
    }

    suspend fun importTemplatesBackupJson(raw: String, mode: BackupImportMode) {
        val backup = GymBackupJson.decodeTemplates(raw)
        db.withTransaction {
            if (mode == BackupImportMode.REPLACE) {
                // Children first, then parents (workouts.templateId → NULL via SET_NULL)
                templateExercises.deleteAll()
                templates.deleteAll()
            }
            // exercises BEFORE template_exercises; never REPLACE-delete (RESTRICT from workouts)
            ensureExercisesForImport(
                backup.exercises,
                backup.templateExercises.map {
                    Triple(it.exerciseId, it.nameSnapshot, it.muscleGroup)
                },
            )
            if (backup.templates.isNotEmpty()) templates.upsertAll(backup.templates)
            if (backup.templateExercises.isNotEmpty()) {
                templateExercises.upsertAll(backup.templateExercises)
            }
        }
    }

    /** Insert/update exercises without DELETE so workout_exercises RESTRICT FK stays happy. */
    private suspend fun ensureExercisesForImport(
        exercises: List<ExerciseEntity>,
        refs: List<Triple<String, String, String?>>,
    ) {
        val byId = linkedMapOf<String, ExerciseEntity>()
        exercises.forEach { byId[it.id] = it }
        refs.forEach { (id, name, muscle) ->
            if (id.isBlank()) return@forEach
            val existing = byId[id]
            if (existing == null) {
                byId[id] = ExerciseEntity(
                    id = id,
                    name = name.ifBlank { "Упражнение" },
                    muscleGroup = muscle ?: MuscleGroup.OTHER.name,
                    defaultEquipmentId = null,
                )
            } else if (existing.muscleGroup == null && muscle != null) {
                byId[id] = existing.copy(muscleGroup = muscle)
            }
        }
        if (byId.isEmpty()) return
        exerciseDao.upsertAllPreserveFk(byId.values.toList())
    }

    private enum class ProgressSide { FULL, A, B }

    /**
     * A/B labels for a combined workout block: prefer [WorkoutExerciseEntity.partA]/[WorkoutExerciseEntity.partB],
     * else split [WorkoutExerciseEntity.nameSnapshot] («A · B»).
     */
    private fun resolveProgressParts(we: WorkoutExerciseEntity): Pair<String, String>? {
        val a = we.partA?.trim().orEmpty()
        val b = we.partB?.trim().orEmpty()
        if (we.isSuperset || Notation.isCombinedCatalogName(we.nameSnapshot)) {
            if (a.isNotEmpty() && b.isNotEmpty()) return a to b
            Notation.splitCombinedCatalogName(we.nameSnapshot)?.let { return it }
        }
        return null
    }

    private fun setWorkingKg(set: SetEntity): Double {
        val added = set.addedWeightKg?.takeIf { it != 0.0 }
        val main = if (added != null) added else set.weightKg
        return maxOf(main, set.bWeightKg ?: 0.0)
    }

    private fun setWorkingKgA(set: SetEntity): Double {
        val added = set.addedWeightKg?.takeIf { it != 0.0 }
        return if (added != null) added else set.weightKg
    }

    private fun setReps(set: SetEntity): Int {
        val a = set.reps + (set.extraReps ?: 0)
        val b = set.bReps ?: 0
        return a + b
    }

    private fun setRepsA(set: SetEntity): Int = set.reps + (set.extraReps ?: 0)

    private fun setVolumeKg(set: SetEntity): Double {
        val added = set.addedWeightKg?.takeIf { it != 0.0 }
        val mainKg = if (added != null) added else set.weightKg
        val aReps = set.reps + (set.extraReps ?: 0)
        val bReps = set.bReps ?: 0
        return mainKg * aReps + (set.bWeightKg ?: 0.0) * bReps
    }

    private fun setVolumeKgA(set: SetEntity): Double = setWorkingKgA(set) * setRepsA(set)

    private fun SetEntity.asSideAOnly(): SetEntity = copy(
        bWeightKg = null,
        bLoadKind = null,
        bReps = null,
        bBarKg = null,
        bEquipmentId = null,
    )

    private fun SetEntity.asSideBOnly(): SetEntity = copy(
        weightKg = bWeightKg ?: 0.0,
        loadKind = bLoadKind ?: LoadKind.MACHINE,
        reps = bReps ?: 0,
        extraReps = null,
        addedWeightKg = null,
        barKg = bBarKg,
        equipmentId = bEquipmentId,
        bWeightKg = null,
        bLoadKind = null,
        bReps = null,
        bBarKg = null,
        bEquipmentId = null,
    )

    private fun progressPointFromSets(
        workout: WorkoutEntity,
        lineSets: List<SetEntity>,
        side: ProgressSide,
    ): ProgressPoint? {
        // Project B → A fields first; then always read A-side metrics.
        // (Reading bWeight/bReps after asSideBOnly() always looked empty.)
        val projected = when (side) {
            ProgressSide.FULL -> lineSets
            ProgressSide.A -> lineSets.map { it.asSideAOnly() }
            ProgressSide.B -> lineSets.map { it.asSideBOnly() }
        }
        if (projected.isEmpty()) return null
        val kgOf: (SetEntity) -> Double =
            if (side == ProgressSide.FULL) ::setWorkingKg else ::setWorkingKgA
        val repsOf: (SetEntity) -> Int =
            if (side == ProgressSide.FULL) ::setReps else ::setRepsA
        val volOf: (SetEntity) -> Double =
            if (side == ProgressSide.FULL) ::setVolumeKg else ::setVolumeKgA
        val best = projected.maxWithOrNull(
            compareBy<SetEntity> { kgOf(it) }.thenBy { repsOf(it) },
        ) ?: return null
        if (kgOf(best) == 0.0 && repsOf(best) == 0 && projected.all { repsOf(it) == 0 }) {
            return null
        }
        return ProgressPoint(
            epochDay = workout.epochDay,
            dateLabel = Dates.format(workout.epochDay),
            weekdayLabel = Dates.weekdayShort(workout.epochDay),
            maxKg = kgOf(best),
            repsAtMax = repsOf(best),
            totalReps = projected.sumOf { repsOf(it) },
            volumeKg = projected.sumOf { volOf(it) },
            setCount = projected.size,
            setLines = Notation.formatSetLines(projected),
        )
    }

    private fun mergeProgressPoints(points: List<ProgressPoint>): ProgressPoint {
        if (points.size == 1) return points.first()
        val best = points.maxWith(
            compareBy<ProgressPoint> { it.maxKg }.thenBy { it.repsAtMax },
        )
        return ProgressPoint(
            epochDay = best.epochDay,
            dateLabel = best.dateLabel,
            weekdayLabel = best.weekdayLabel,
            maxKg = best.maxKg,
            repsAtMax = best.repsAtMax,
            totalReps = points.sumOf { it.totalReps },
            volumeKg = points.sumOf { it.volumeKg },
            setCount = points.sumOf { it.setCount },
            setLines = points.flatMap { it.setLines },
        )
    }

    private suspend fun persistExerciseFromTemplate(row: TemplateExerciseEntity) {
        workoutExercises.applySuperset(
            row.exerciseId,
            row.isSuperset,
            row.partA,
            row.partB,
            row.nameSnapshot.trim(),
        )
        workoutExercises.updateMuscleGroupForExercise(row.exerciseId, row.muscleGroup)
        val name = row.nameSnapshot.trim()
        // For new combined-superset catalog rows, copy part A's default equipment when known.
        // Singles pass null so COALESCE keeps the existing catalog default.
        val defaultEqId = if (row.isSuperset) {
            row.partA?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { exerciseDao.findByName(it)?.defaultEquipmentId }
        } else {
            null
        }
        exerciseDao.upsertPreserveFk(row.exerciseId, name, row.muscleGroup, defaultEqId)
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
                comment = we.notes?.trim()?.takeIf { it.isNotEmpty() },
                isCurrentWorkout = we.workoutId == currentWorkoutId,
            )
        }
    }

    suspend fun buildWorkoutSpreadsheet(fromDay: Long, toDay: Long): WorkoutSpreadsheet? {
        val start = minOf(fromDay, toDay)
        val end = maxOf(fromDay, toDay)
        val periodWorkouts = workouts.getInPeriod(start, end)
        if (periodWorkouts.isEmpty()) return null
        val weList = workoutExercises.forWorkouts(periodWorkouts.map { it.id })
        val weByWorkout = weList.groupBy { it.workoutId }
        val setList = if (weList.isEmpty()) {
            emptyList()
        } else {
            sets.forWorkoutExercises(weList.map { it.id })
        }
        val setsByWe = setList.groupBy { it.workoutExerciseId }
        val headers = listOf(
            "Дата",
            "День",
            "Тренировка",
            "Статус",
            "Упражнение",
            "Подход",
            "Запись",
            "Комментарий",
        )
        val rows = mutableListOf<List<String>>()
        for (workout in periodWorkouts) {
            val status = if (workout.status == WorkoutStatus.DONE) "завершена" else "не завершена"
            val date = Dates.format(workout.epochDay)
            val weekday = Dates.weekdayShort(workout.epochDay)
            val name = Notation.displayTemplateName(workout.templateNameSnapshot)
            val workoutNote = workout.notes.orEmpty()
            val exercises = weByWorkout[workout.id].orEmpty().sortedBy { it.orderIndex }
            if (exercises.isEmpty()) {
                rows += listOf(date, weekday, name, status, "", "", "", workoutNote)
                continue
            }
            for (exercise in exercises) {
                val comment = listOfNotNull(
                    workoutNote.takeIf { it.isNotBlank() },
                    exercise.notes?.trim()?.takeIf { it.isNotEmpty() },
                ).joinToString(" · ")
                val exerciseSets = setsByWe[exercise.id].orEmpty().sortedBy { it.orderIndex }
                if (exerciseSets.isEmpty()) {
                    rows += listOf(
                        date, weekday, name, status, exercise.nameSnapshot, "", "", comment,
                    )
                    continue
                }
                exerciseSets.forEachIndexed { index, set ->
                    rows += listOf(
                        date,
                        weekday,
                        name,
                        status,
                        exercise.nameSnapshot,
                        (index + 1).toString(),
                        Notation.formatSetLine(set),
                        comment,
                    )
                }
            }
        }
        val fileName = "trenirovki_${Dates.fileStamp(start)}_${Dates.fileStamp(end)}.xls"
        return WorkoutSpreadsheet(
            xml = ExcelSpreadsheet.workbook("Тренировки", headers, rows),
            fileName = fileName,
        )
    }

    companion object {
        const val INLINE_HISTORY = 3
    }
}
