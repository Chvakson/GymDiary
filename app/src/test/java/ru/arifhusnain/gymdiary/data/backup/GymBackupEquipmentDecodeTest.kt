package ru.arifhusnain.gymdiary.data.backup

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.arifhusnain.gymdiary.data.model.EquipmentKind

class GymBackupEquipmentDecodeTest {

    @Test
    fun decodeWorkouts_keepsOtherPlatformKg() {
        val raw = """
            {
              "format": "gymdiary-workouts",
              "version": 6,
              "exportedAtMillis": 0,
              "exercises": [],
              "workouts": [],
              "workoutExercises": [],
              "sets": [],
              "settings": {
                "defaultBarId": "bar",
                "equipment": [
                  {"id":"bar","name":"Гриф","kg":20,"kind":"BAR","pair":false},
                  {"id":"hack","name":"Гакк","kg":15,"kind":"OTHER","pair":false}
                ]
              }
            }
        """.trimIndent()
        val backup = GymBackupJson.decodeWorkouts(raw)
        val hack = backup.settings.equipment.single { it.id == "hack" }
        assertEquals(EquipmentKind.OTHER, hack.kind)
        assertEquals(15.0, hack.kg, 0.0)
    }
}
