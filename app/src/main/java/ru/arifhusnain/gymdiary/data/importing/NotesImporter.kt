package ru.arifhusnain.gymdiary.data.importing

import ru.arifhusnain.gymdiary.data.local.AppDatabase
import ru.arifhusnain.gymdiary.data.local.SeedData
import ru.arifhusnain.gymdiary.data.local.entity.ExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutExerciseEntity
import ru.arifhusnain.gymdiary.data.model.WorkoutStatus
import ru.arifhusnain.gymdiary.data.settings.SettingsStore
import ru.arifhusnain.gymdiary.domain.SetLineParser
import java.time.LocalDate

class NotesImporter(
    private val db: AppDatabase,
    private val settings: SettingsStore,
) {
    suspend fun importOnce() {
        refreshCatalog()
        if (settings.isNotesImported()) return
        db.workoutDao().deleteImported()
        val weIds = mutableMapOf<Pair<String, String>, String>()
        val workoutIds = mutableMapOf<Pair<Long, String>, String>()

        for (note in NotesImportData.workouts.sortedBy { it.date }) {
            ensureNoteWorkout(note, workoutIds, weIds)
        }

        val lastLine = mutableMapOf<String, String>()
        for (note in NotesImportData.workouts.sortedBy { it.date }) {
            for (ex in note.exercises) {
                if (ex.linesOldestFirst.isEmpty()) continue
                val last = ex.linesOldestFirst.last()
                val seen = lastLine[ex.exerciseId]
                if (seen == null) {
                    val prefix = ex.linesOldestFirst.dropLast(1)
                    prefix.forEachIndexed { i, line ->
                        val daysBack = 7L * (prefix.size - i)
                        val synthDate = note.date.minusDays(daysBack)
                        val wid = ensureSynthWorkout(note, synthDate, workoutIds, weIds)
                        putSets(wid, ex.exerciseId, ex.name, line, weIds, done = true)
                    }
                    val wid = workoutIds.getValue(note.date.toEpochDay() to note.templateId)
                    putSets(wid, ex.exerciseId, ex.name, last, weIds, done = ex.done)
                    lastLine[ex.exerciseId] = last
                } else if (last != seen || ex.done) {
                    val wid = workoutIds.getValue(note.date.toEpochDay() to note.templateId)
                    putSets(wid, ex.exerciseId, ex.name, last, weIds, done = ex.done)
                    lastLine[ex.exerciseId] = last
                }
            }
        }
        settings.setNotesImported(true)
    }

    private suspend fun refreshCatalog() {
        db.exerciseDao().insertAll(SeedData.exercises)
        val existing = db.exerciseDao().getAll().associateBy { it.id }
        for (ex in SeedData.exercises) {
            val old = existing[ex.id]
            if (old != null && old.name != ex.name) {
                db.exerciseDao().update(ExerciseEntity(ex.id, ex.name))
            }
        }
        db.templateDao().insertAll(SeedData.templates)
        db.templateExerciseDao().deleteAll()
        db.templateExerciseDao().insertAll(SeedData.templateExercises)
    }

    private suspend fun ensureNoteWorkout(
        note: NoteWorkout,
        workoutIds: MutableMap<Pair<Long, String>, String>,
        weIds: MutableMap<Pair<String, String>, String>,
    ) {
        val key = note.date.toEpochDay() to note.templateId
        if (workoutIds.containsKey(key)) return
        val workout = WorkoutEntity(
            id = note.id,
            epochDay = note.date.toEpochDay(),
            templateId = note.templateId,
            templateNameSnapshot = note.templateName,
            status = WorkoutStatus.DONE,
            notes = "из заметок Vivo",
            startedAtMillis = note.date.toEpochDay() * 86_400_000L,
            finishedAtMillis = note.date.toEpochDay() * 86_400_000L + 3_600_000L,
        )
        db.workoutDao().insert(workout)
        workoutIds[key] = note.id
        insertTemplateExercises(note.id, note.templateId, note.exercises.associate { it.exerciseId to it.done }, weIds)
    }

    private suspend fun ensureSynthWorkout(
        sample: NoteWorkout,
        date: LocalDate,
        workoutIds: MutableMap<Pair<Long, String>, String>,
        weIds: MutableMap<Pair<String, String>, String>,
    ): String {
        var day = date
        while (true) {
            val key = day.toEpochDay() to sample.templateId
            val existing = workoutIds[key] ?: db.workoutDao()
                .getByDateAndTemplate(day.toEpochDay(), sample.templateId)?.id
            if (existing != null) {
                workoutIds[key] = existing
                return existing
            }
            val clashOther = db.workoutDao().getByDateAndTemplate(day.toEpochDay(), sample.templateId)
            if (clashOther == null) {
                val id = "import-synth-$day-${sample.templateId.substringAfterLast('-')}"
                db.workoutDao().insert(
                    WorkoutEntity(
                        id = id,
                        epochDay = day.toEpochDay(),
                        templateId = sample.templateId,
                        templateNameSnapshot = sample.templateName,
                        status = WorkoutStatus.DONE,
                        notes = "история из заметки ${sample.date}",
                        startedAtMillis = day.toEpochDay() * 86_400_000L,
                        finishedAtMillis = day.toEpochDay() * 86_400_000L + 3_600_000L,
                    ),
                )
                workoutIds[key] = id
                insertTemplateExercises(id, sample.templateId, emptyMap(), weIds)
                return id
            }
            day = day.minusDays(1)
        }
    }

    private suspend fun insertTemplateExercises(
        workoutId: String,
        templateId: String,
        doneByExercise: Map<String, Boolean>,
        weIds: MutableMap<Pair<String, String>, String>,
    ) {
        val rows = SeedData.templateExercises.filter { it.templateId == templateId }
        val entities = rows.map { te ->
            val weId = "import-we-$workoutId-${te.exerciseId}"
            weIds[workoutId to te.exerciseId] = weId
            WorkoutExerciseEntity(
                id = weId,
                workoutId = workoutId,
                exerciseId = te.exerciseId,
                nameSnapshot = te.nameSnapshot,
                orderIndex = te.orderIndex,
                isDone = doneByExercise[te.exerciseId] ?: false,
                notes = null,
            )
        }
        db.workoutExerciseDao().insertAll(entities)
    }

    private suspend fun putSets(
        workoutId: String,
        exerciseId: String,
        name: String,
        line: String,
        weIds: MutableMap<Pair<String, String>, String>,
        done: Boolean,
    ) {
        val weId = weIds.getOrPut(workoutId to exerciseId) {
            "import-we-$workoutId-$exerciseId"
        }
        val existing = db.workoutExerciseDao().get(weId)
        if (existing == null) {
            db.workoutExerciseDao().insertAll(
                listOf(
                    WorkoutExerciseEntity(
                        id = weId,
                        workoutId = workoutId,
                        exerciseId = exerciseId,
                        nameSnapshot = name,
                        orderIndex = 99,
                        isDone = done,
                        notes = null,
                    ),
                ),
            )
        } else if (done && !existing.isDone) {
            db.workoutExerciseDao().update(existing.copy(isDone = true, nameSnapshot = name))
        }
        val parsed = SetLineParser.toEntities(weId, line)
        val sets = parsed.mapIndexed { index, set ->
            set.copy(id = "import-set-$weId-$index", orderIndex = index)
        }
        db.setDao().replaceForWorkoutExercise(weId, sets)
    }
}
