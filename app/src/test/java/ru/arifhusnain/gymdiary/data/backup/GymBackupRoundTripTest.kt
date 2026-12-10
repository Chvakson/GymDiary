package ru.arifhusnain.gymdiary.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.arifhusnain.gymdiary.data.local.entity.ExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateEntity
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutExerciseEntity
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WeightMode
import ru.arifhusnain.gymdiary.data.model.WorkoutStatus

class GymBackupRoundTripTest {

    private val equipment = listOf(
        EquipmentPreset("bar-20", "Гриф", 20.0, EquipmentKind.BAR),
        EquipmentPreset("hack", "Гакк", 12.0, EquipmentKind.OTHER, pair = false),
    )

    private val exercises = listOf(
        ExerciseEntity(
            id = "ex-bar",
            name = "Жим",
            muscleGroup = "CHEST",
            defaultEquipmentId = "bar-20",
            weightMode = WeightMode.TOTAL,
            doubleForVolume = false,
            platformKg = 0.0,
        ),
        ExerciseEntity(
            id = "ex-hack",
            name = "Гакк-присед",
            muscleGroup = "LEGS",
            defaultEquipmentId = "hack",
            weightMode = WeightMode.TOTAL,
            doubleForVolume = true,
            platformKg = 25.0,
        ),
        ExerciseEntity(
            id = "ex-stack",
            name = "Тяга блока",
            muscleGroup = "BACK",
            defaultEquipmentId = null,
            weightMode = WeightMode.STACK,
            doubleForVolume = false,
            platformKg = 0.0,
        ),
    )

    @Test
    fun workouts_roundTrip_keepsWeightModeAndPlatform() {
        val workout = WorkoutEntity(
            id = "w1",
            epochDay = 20_000L,
            templateId = null,
            templateNameSnapshot = "Тест",
            status = WorkoutStatus.DONE,
            notes = "note & <tag>",
            startedAtMillis = 1L,
            finishedAtMillis = 2L,
        )
        val we = WorkoutExerciseEntity(
            id = "we1",
            workoutId = "w1",
            exerciseId = "ex-hack",
            nameSnapshot = "Гакк-присед",
            orderIndex = 0,
            isDone = true,
            notes = null,
            isSuperset = false,
            partA = null,
            partB = null,
            muscleGroup = "LEGS",
        )
        val set = SetEntity(
            id = "s1",
            workoutExerciseId = "we1",
            orderIndex = 0,
            weightKg = 75.0,
            loadKind = LoadKind.MACHINE,
            reps = 8,
            extraReps = null,
            addedWeightKg = null,
            note = null,
            barKg = 25.0,
            equipmentId = "hack",
        )
        val json = GymBackupJson.encodeWorkouts(
            WorkoutsBackup(
                version = WorkoutsBackup.CURRENT_VERSION,
                exportedAtMillis = 123L,
                exercises = exercises,
                workouts = listOf(workout),
                workoutExercises = listOf(we),
                sets = listOf(set),
                settings = SettingsBackup(defaultBarId = "bar-20", equipment = equipment),
            ),
        )
        assertTrue(json.contains("\"platformKg\": 25"))
        assertTrue(json.contains("\"weightMode\": \"TOTAL\""))
        assertTrue(json.contains("\"format\": \"gymdiary-workouts\""))
        assertTrue(json.contains("\"version\": ${WorkoutsBackup.CURRENT_VERSION}"))

        val decoded = GymBackupJson.decodeWorkouts(json)
        assertEquals(WorkoutsBackup.CURRENT_VERSION, decoded.version)
        assertEquals(3, decoded.exercises.size)
        val hack = decoded.exercises.single { it.id == "ex-hack" }
        assertEquals(WeightMode.TOTAL, hack.weightMode)
        assertEquals(true, hack.doubleForVolume)
        assertEquals(25.0, hack.platformKg, 0.0)
        assertEquals("hack", hack.defaultEquipmentId)
        assertEquals(12.0, decoded.settings.equipment.single { it.id == "hack" }.kg, 0.0)
        assertEquals(75.0, decoded.sets.single().weightKg, 0.0)
        assertEquals("note & <tag>", decoded.workouts.single().notes)
    }

    @Test
    fun templates_roundTrip_keepsExercisePlatform() {
        val json = GymBackupJson.encodeTemplates(
            TemplatesBackup(
                version = TemplatesBackup.CURRENT_VERSION,
                exportedAtMillis = 1L,
                exercises = exercises,
                templates = listOf(
                    TemplateEntity(id = "t1", name = "A", sortOrder = 0, typicalWeekdaysHint = null),
                ),
                templateExercises = listOf(
                    TemplateExerciseEntity(
                        id = "te1",
                        templateId = "t1",
                        exerciseId = "ex-hack",
                        nameSnapshot = "Гакк-присед",
                        orderIndex = 0,
                        isSuperset = false,
                        partA = null,
                        partB = null,
                        muscleGroup = "LEGS",
                    ),
                ),
            ),
        )
        assertTrue(json.contains("\"format\": \"gymdiary-templates\""))
        val decoded = GymBackupJson.decodeTemplates(json)
        assertEquals(TemplatesBackup.CURRENT_VERSION, decoded.version)
        val hack = decoded.exercises.single { it.id == "ex-hack" }
        assertEquals(25.0, hack.platformKg, 0.0)
        assertEquals(WeightMode.TOTAL, hack.weightMode)
        // Templates encode without equipment list — id must still round-trip.
        assertEquals("hack", hack.defaultEquipmentId)
    }

    @Test
    fun workouts_v5WithoutPlatform_importsAsZero() {
        val raw = """
            {
              "format": "gymdiary-workouts",
              "version": 5,
              "exportedAtMillis": 0,
              "exercises": [
                {
                  "id": "ex1",
                  "name": "Жим",
                  "muscleGroup": "CHEST",
                  "defaultEquipmentId": "bar-20",
                  "defaultEquipmentName": "Гриф",
                  "weightMode": "TOTAL",
                  "doubleForVolume": false
                }
              ],
              "workouts": [],
              "workoutExercises": [],
              "sets": [],
              "settings": {
                "defaultBarId": "bar-20",
                "equipment": [
                  {"id":"bar-20","name":"Гриф","kg":20,"kind":"BAR","pair":false}
                ]
              }
            }
        """.trimIndent()
        val decoded = GymBackupJson.decodeWorkouts(raw)
        assertEquals(0.0, decoded.exercises.single().platformKg, 0.0)
        assertEquals(WeightMode.TOTAL, decoded.exercises.single().weightMode)
    }

    @Test
    fun templates_v3WithoutPlatform_importsAsZero() {
        val raw = """
            {
              "format": "gymdiary-templates",
              "version": 3,
              "exportedAtMillis": 0,
              "exercises": [
                {
                  "id": "ex1",
                  "name": "Тяга",
                  "muscleGroup": "BACK",
                  "weightMode": "STACK",
                  "doubleForVolume": false
                }
              ],
              "templates": [],
              "templateExercises": []
            }
        """.trimIndent()
        val decoded = GymBackupJson.decodeTemplates(raw)
        assertEquals(0.0, decoded.exercises.single().platformKg, 0.0)
        assertEquals(WeightMode.STACK, decoded.exercises.single().weightMode)
    }

    @Test
    fun detectKind_matchesFormats() {
        assertEquals(
            BackupKind.WORKOUTS,
            GymBackupJson.detectKind("""{"format":"gymdiary-workouts"}"""),
        )
        assertEquals(
            BackupKind.TEMPLATES,
            GymBackupJson.detectKind("""{"format":"gymdiary-templates"}"""),
        )
    }
}
