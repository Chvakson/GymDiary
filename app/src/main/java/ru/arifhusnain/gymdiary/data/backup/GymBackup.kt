package ru.arifhusnain.gymdiary.data.backup

import org.json.JSONArray
import org.json.JSONObject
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
import ru.arifhusnain.gymdiary.domain.MuscleGroup
import ru.arifhusnain.gymdiary.domain.WeightMath

data class SettingsBackup(
    val defaultBarId: String,
    val equipment: List<EquipmentPreset>,
)

data class WorkoutsBackup(
    val version: Int,
    val exportedAtMillis: Long,
    val exercises: List<ExerciseEntity>,
    val workouts: List<WorkoutEntity>,
    val workoutExercises: List<WorkoutExerciseEntity>,
    val sets: List<SetEntity>,
    val settings: SettingsBackup,
) {
    companion object {
        const val FORMAT = "gymdiary-workouts"
        /**
         * v1 baseline; v2 muscleGroup; v3 warmup/cooldown; v4 first play / last stop stamps;
         * v5 weightMode / doubleForVolume on exercises; v6 platformKg on exercises.
         */
        const val CURRENT_VERSION = 6
    }
}

data class TemplatesBackup(
    val version: Int,
    val exportedAtMillis: Long,
    val exercises: List<ExerciseEntity>,
    val templates: List<TemplateEntity>,
    val templateExercises: List<TemplateExerciseEntity>,
) {
    companion object {
        const val FORMAT = "gymdiary-templates"
        /**
         * v1 = baseline; v2 = optional muscleGroup on exercises / template_exercises;
         * v3 = weightMode / doubleForVolume on exercises; v4 = platformKg on exercises.
         */
        const val CURRENT_VERSION = 4
    }
}

enum class BackupImportMode {
    REPLACE,
    MERGE,
}

enum class BackupKind {
    WORKOUTS,
    TEMPLATES,
}

object GymBackupJson {
    fun encodeWorkouts(backup: WorkoutsBackup): String {
        val root = JSONObject()
        root.put("format", WorkoutsBackup.FORMAT)
        root.put("version", backup.version)
        root.put("exportedAtMillis", backup.exportedAtMillis)
        root.put("exercises", encodeExercises(backup.exercises, backup.settings.equipment))
        root.put("workouts", encodeWorkoutsList(backup.workouts))
        root.put("workoutExercises", encodeWorkoutExercises(backup.workoutExercises))
        root.put("sets", encodeSets(backup.sets))
        root.put("settings", encodeSettings(backup.settings))
        return root.toString(2)
    }

    fun encodeTemplates(backup: TemplatesBackup): String {
        val root = JSONObject()
        root.put("format", TemplatesBackup.FORMAT)
        root.put("version", backup.version)
        root.put("exportedAtMillis", backup.exportedAtMillis)
        root.put("exercises", encodeExercises(backup.exercises, emptyList()))
        root.put("templates", encodeTemplatesList(backup.templates))
        root.put("templateExercises", encodeTemplateExercises(backup.templateExercises))
        return root.toString(2)
    }

    fun decodeWorkouts(raw: String): WorkoutsBackup {
        val root = JSONObject(raw)
        requireFormat(root, WorkoutsBackup.FORMAT, WorkoutsBackup.CURRENT_VERSION)
        val settingsObj = root.optJSONObject("settings") ?: JSONObject()
        val equipment = decodeEquipment(settingsObj.optJSONArray("equipment"))
        return WorkoutsBackup(
            version = root.optInt("version", 0),
            exportedAtMillis = root.optLong("exportedAtMillis", 0L),
            exercises = decodeExercises(root.optJSONArray("exercises"), equipment),
            workouts = decodeWorkoutsList(root.optJSONArray("workouts")),
            workoutExercises = decodeWorkoutExercises(root.optJSONArray("workoutExercises")),
            sets = decodeSets(root.optJSONArray("sets")),
            settings = SettingsBackup(
                defaultBarId = settingsObj.optString("defaultBarId"),
                equipment = equipment,
            ),
        )
    }

    fun decodeTemplates(raw: String): TemplatesBackup {
        val root = JSONObject(raw)
        requireFormat(root, TemplatesBackup.FORMAT, TemplatesBackup.CURRENT_VERSION)
        return TemplatesBackup(
            version = root.optInt("version", 0),
            exportedAtMillis = root.optLong("exportedAtMillis", 0L),
            exercises = decodeExercises(root.optJSONArray("exercises"), emptyList()),
            templates = decodeTemplatesList(root.optJSONArray("templates")),
            templateExercises = decodeTemplateExercises(root.optJSONArray("templateExercises")),
        )
    }

    fun detectKind(raw: String): BackupKind {
        val format = JSONObject(raw).optString("format")
        return when (format) {
            WorkoutsBackup.FORMAT -> BackupKind.WORKOUTS
            TemplatesBackup.FORMAT -> BackupKind.TEMPLATES
            else -> error("Неизвестный формат бэкапа: $format")
        }
    }

    private fun requireFormat(root: JSONObject, expected: String, maxVersion: Int) {
        val format = root.optString("format")
        if (format != expected) {
            error("Ожидался $expected, в файле: ${format.ifBlank { "нет format" }}")
        }
        val version = root.optInt("version", 0)
        if (version < 1 || version > maxVersion) {
            error("Неподдерживаемая версия бэкапа: $version")
        }
    }

    private fun encodeExercises(
        items: List<ExerciseEntity>,
        equipment: List<EquipmentPreset>,
    ): JSONArray =
        JSONArray().also { arr ->
            items.forEach { e ->
                val eqName = e.defaultEquipmentId?.let { id ->
                    equipment.find { it.id == id }?.name
                }
                arr.put(
                    JSONObject()
                        .put("id", e.id)
                        .put("name", e.name)
                        .put("muscleGroup", e.muscleGroup ?: MuscleGroup.OTHER.name)
                        .put("defaultEquipmentId", e.defaultEquipmentId)
                        .put("defaultEquipmentName", eqName)
                        .put("weightMode", e.weightMode.name)
                        .put("doubleForVolume", e.doubleForVolume)
                        .put("platformKg", e.platformKg),
                )
            }
        }

    private fun encodeTemplatesList(items: List<TemplateEntity>): JSONArray =
        JSONArray().also { arr ->
            items.forEach { t ->
                arr.put(
                    JSONObject()
                        .put("id", t.id)
                        .put("name", t.name)
                        .put("sortOrder", t.sortOrder)
                        .put("typicalWeekdaysHint", t.typicalWeekdaysHint),
                )
            }
        }

    private fun encodeTemplateExercises(items: List<TemplateExerciseEntity>): JSONArray =
        JSONArray().also { arr ->
            items.forEach { te ->
                arr.put(
                    JSONObject()
                        .put("id", te.id)
                        .put("templateId", te.templateId)
                        .put("exerciseId", te.exerciseId)
                        .put("nameSnapshot", te.nameSnapshot)
                        .put("orderIndex", te.orderIndex)
                        .put("isSuperset", te.isSuperset)
                        .put("partA", te.partA)
                        .put("partB", te.partB)
                        .put("muscleGroup", te.muscleGroup ?: MuscleGroup.OTHER.name),
                )
            }
        }

    private fun encodeWorkoutsList(items: List<WorkoutEntity>): JSONArray =
        JSONArray().also { arr ->
            items.forEach { w ->
                arr.put(
                    JSONObject()
                        .put("id", w.id)
                        .put("epochDay", w.epochDay)
                        .put("templateId", w.templateId)
                        .put("templateNameSnapshot", w.templateNameSnapshot)
                        .put("status", w.status.name)
                        .put("notes", w.notes)
                        .put("startedAtMillis", w.startedAtMillis)
                        .put("finishedAtMillis", w.finishedAtMillis)
                        .put("warmupNote", w.warmupNote)
                        .put("cooldownNote", w.cooldownNote)
                        .put("warmupElapsedMs", w.warmupElapsedMs)
                        .put("cooldownElapsedMs", w.cooldownElapsedMs)
                        .put("warmupFirstPlayAtMillis", w.warmupFirstPlayAtMillis)
                        .put("warmupLastStopAtMillis", w.warmupLastStopAtMillis)
                        .put("cooldownFirstPlayAtMillis", w.cooldownFirstPlayAtMillis)
                        .put("cooldownLastStopAtMillis", w.cooldownLastStopAtMillis),
                )
            }
        }

    private fun encodeWorkoutExercises(items: List<WorkoutExerciseEntity>): JSONArray =
        JSONArray().also { arr ->
            items.forEach { we ->
                arr.put(
                    JSONObject()
                        .put("id", we.id)
                        .put("workoutId", we.workoutId)
                        .put("exerciseId", we.exerciseId)
                        .put("nameSnapshot", we.nameSnapshot)
                        .put("orderIndex", we.orderIndex)
                        .put("isDone", we.isDone)
                        .put("notes", we.notes)
                        .put("isSuperset", we.isSuperset)
                        .put("partA", we.partA)
                        .put("partB", we.partB)
                        .put("muscleGroup", we.muscleGroup ?: MuscleGroup.OTHER.name),
                )
            }
        }

    private fun encodeSets(items: List<SetEntity>): JSONArray =
        JSONArray().also { arr ->
            items.forEach { s ->
                arr.put(
                    JSONObject()
                        .put("id", s.id)
                        .put("workoutExerciseId", s.workoutExerciseId)
                        .put("orderIndex", s.orderIndex)
                        .put("weightKg", s.weightKg)
                        .put("loadKind", s.loadKind.name)
                        .put("reps", s.reps)
                        .put("extraReps", s.extraReps)
                        .put("addedWeightKg", s.addedWeightKg)
                        .put("note", s.note)
                        .put("barKg", s.barKg)
                        .put("equipmentId", s.equipmentId)
                        .put("bWeightKg", s.bWeightKg)
                        .put("bLoadKind", s.bLoadKind?.name)
                        .put("bReps", s.bReps)
                        .put("bBarKg", s.bBarKg)
                        .put("bEquipmentId", s.bEquipmentId),
                )
            }
        }

    private fun encodeSettings(settings: SettingsBackup): JSONObject =
        JSONObject()
            .put("defaultBarId", settings.defaultBarId)
            .put(
                "equipment",
                JSONArray().also { arr ->
                    settings.equipment.forEach { eq ->
                        arr.put(
                            JSONObject()
                                .put("id", eq.id)
                                .put("name", eq.name)
                                .put("kg", eq.kg)
                                .put("kind", eq.kind.name)
                                .put("pair", eq.pair),
                        )
                    }
                },
            )

    private fun decodeExercises(
        arr: JSONArray?,
        equipment: List<EquipmentPreset>,
    ): List<ExerciseEntity> =
        arr.orEmpty().mapObjects { o ->
            val byId = o.nullableString("defaultEquipmentId")
            val byName = o.nullableString("defaultEquipmentName")
            val mode = BackupExerciseParse.weightMode(o.nullableString("weightMode"))
            val doubleRaw = o.optBoolean("doubleForVolume", false)
            ExerciseEntity(
                id = o.getString("id"),
                name = o.getString("name"),
                muscleGroup = BackupExerciseParse.muscleGroup(o.nullableString("muscleGroup")),
                defaultEquipmentId = BackupExerciseParse.defaultEquipmentId(
                    byId = byId,
                    byName = byName,
                    equipment = equipment,
                ),
                weightMode = mode,
                doubleForVolume = WeightMath.normalizeDoubleForVolume(mode, doubleRaw),
                platformKg = o.optDouble("platformKg", 0.0).coerceAtLeast(0.0),
            )
        }

    private fun decodeTemplatesList(arr: JSONArray?): List<TemplateEntity> =
        arr.orEmpty().mapObjects { o ->
            TemplateEntity(
                id = o.getString("id"),
                name = o.getString("name"),
                sortOrder = o.getInt("sortOrder"),
                typicalWeekdaysHint = o.nullableString("typicalWeekdaysHint"),
            )
        }

    private fun decodeTemplateExercises(arr: JSONArray?): List<TemplateExerciseEntity> =
        arr.orEmpty().mapObjects { o ->
            TemplateExerciseEntity(
                id = o.getString("id"),
                templateId = o.getString("templateId"),
                exerciseId = o.getString("exerciseId"),
                nameSnapshot = o.getString("nameSnapshot"),
                orderIndex = o.getInt("orderIndex"),
                isSuperset = o.optBoolean("isSuperset", false),
                partA = o.nullableString("partA"),
                partB = o.nullableString("partB"),
                muscleGroup = BackupExerciseParse.muscleGroup(o.nullableString("muscleGroup")),
            )
        }

    private fun decodeWorkoutsList(arr: JSONArray?): List<WorkoutEntity> =
        arr.orEmpty().mapObjects { o ->
            WorkoutEntity(
                id = o.getString("id"),
                epochDay = o.getLong("epochDay"),
                templateId = o.nullableString("templateId"),
                templateNameSnapshot = o.getString("templateNameSnapshot"),
                status = runCatching {
                    WorkoutStatus.valueOf(o.getString("status"))
                }.getOrDefault(WorkoutStatus.DRAFT),
                notes = o.nullableString("notes"),
                startedAtMillis = o.getLong("startedAtMillis"),
                finishedAtMillis = o.nullableLong("finishedAtMillis"),
                warmupNote = o.nullableString("warmupNote"),
                cooldownNote = o.nullableString("cooldownNote"),
                warmupElapsedMs = o.optLong("warmupElapsedMs", 0L),
                cooldownElapsedMs = o.optLong("cooldownElapsedMs", 0L),
                warmupFirstPlayAtMillis = o.nullableLong("warmupFirstPlayAtMillis"),
                warmupLastStopAtMillis = o.nullableLong("warmupLastStopAtMillis"),
                cooldownFirstPlayAtMillis = o.nullableLong("cooldownFirstPlayAtMillis"),
                cooldownLastStopAtMillis = o.nullableLong("cooldownLastStopAtMillis"),
            )
        }

    private fun decodeWorkoutExercises(arr: JSONArray?): List<WorkoutExerciseEntity> =
        arr.orEmpty().mapObjects { o ->
            WorkoutExerciseEntity(
                id = o.getString("id"),
                workoutId = o.getString("workoutId"),
                exerciseId = o.getString("exerciseId"),
                nameSnapshot = o.getString("nameSnapshot"),
                orderIndex = o.getInt("orderIndex"),
                isDone = o.optBoolean("isDone", false),
                notes = o.nullableString("notes"),
                isSuperset = o.optBoolean("isSuperset", false),
                partA = o.nullableString("partA"),
                partB = o.nullableString("partB"),
                muscleGroup = BackupExerciseParse.muscleGroup(o.nullableString("muscleGroup")),
            )
        }

    private fun decodeSets(arr: JSONArray?): List<SetEntity> =
        arr.orEmpty().mapObjects { o ->
            SetEntity(
                id = o.getString("id"),
                workoutExerciseId = o.getString("workoutExerciseId"),
                orderIndex = o.getInt("orderIndex"),
                weightKg = o.getDouble("weightKg"),
                loadKind = runCatching {
                    LoadKind.valueOf(o.getString("loadKind"))
                }.getOrDefault(LoadKind.BAR),
                reps = o.getInt("reps"),
                extraReps = o.nullableInt("extraReps"),
                addedWeightKg = o.nullableDouble("addedWeightKg"),
                note = o.nullableString("note"),
                barKg = o.nullableDouble("barKg"),
                equipmentId = o.nullableString("equipmentId"),
                bWeightKg = o.nullableDouble("bWeightKg"),
                bLoadKind = o.nullableString("bLoadKind")?.let {
                    runCatching { LoadKind.valueOf(it) }.getOrNull()
                },
                bReps = o.nullableInt("bReps"),
                bBarKg = o.nullableDouble("bBarKg"),
                bEquipmentId = o.nullableString("bEquipmentId"),
            )
        }

    private fun decodeEquipment(arr: JSONArray?): List<EquipmentPreset> =
        arr.orEmpty().mapObjects { o ->
            val kind = runCatching {
                EquipmentKind.valueOf(o.optString("kind", EquipmentKind.BAR.name))
            }.getOrDefault(EquipmentKind.BAR)
            EquipmentPreset(
                id = o.getString("id"),
                name = o.optString("name"),
                // BAR = bar kg; OTHER = optional platform/carriage (may be 0).
                kg = o.optDouble("kg", 0.0).coerceAtLeast(0.0),
                kind = kind,
                pair = kind == EquipmentKind.OTHER && o.optBoolean("pair", false),
            )
        }

    private fun JSONArray?.orEmpty(): JSONArray = this ?: JSONArray()

    private fun <T> JSONArray.mapObjects(block: (JSONObject) -> T): List<T> =
        buildList {
            for (i in 0 until length()) {
                val value = opt(i)
                if (value is JSONObject) add(block(value))
            }
        }

    private fun JSONObject.nullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun JSONObject.nullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)

    private fun JSONObject.nullableInt(key: String): Int? =
        if (!has(key) || isNull(key)) null else optInt(key)

    private fun JSONObject.nullableDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key)
}
