package ru.arifhusnain.gymdiary.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.WeightMode
import ru.arifhusnain.gymdiary.domain.MuscleGroup

class BackupExerciseParseTest {

    private val equipment = listOf(
        EquipmentPreset(id = "bar-20", name = "Олимпийский", kg = 20.0, kind = EquipmentKind.BAR),
        EquipmentPreset(id = "db-12", name = "Гантель", kg = 12.0, kind = EquipmentKind.OTHER, pair = true),
    )

    @Test
    fun muscleGroup_defaultsToOtherWhenMissing() {
        assertEquals(MuscleGroup.OTHER.name, BackupExerciseParse.muscleGroup(null))
        assertEquals(MuscleGroup.OTHER.name, BackupExerciseParse.muscleGroup("  "))
    }

    @Test
    fun muscleGroup_keepsProvidedValue() {
        assertEquals("CHEST", BackupExerciseParse.muscleGroup("CHEST"))
    }

    @Test
    fun defaultEquipment_prefersKnownId() {
        assertEquals(
            "bar-20",
            BackupExerciseParse.defaultEquipmentId("bar-20", "wrong-name", equipment),
        )
    }

    @Test
    fun defaultEquipment_keepsIdWhenEquipmentListEmpty() {
        assertEquals(
            "legacy-id",
            BackupExerciseParse.defaultEquipmentId("legacy-id", null, emptyList()),
        )
    }

    @Test
    fun defaultEquipment_resolvesByNameWhenIdUnknown() {
        assertEquals(
            "bar-20",
            BackupExerciseParse.defaultEquipmentId("missing", "Олимпийский", equipment),
        )
    }

    @Test
    fun defaultEquipment_resolvesByChipLabelIncludingPair() {
        // Legacy export used «Name ×2»; current chipLabel may include platform kg.
        assertEquals(
            "db-12",
            BackupExerciseParse.defaultEquipmentId(null, "Гантель ×2", equipment),
        )
        assertEquals(
            "db-12",
            BackupExerciseParse.defaultEquipmentId(
                null,
                equipment.single { it.id == "db-12" }.chipLabel(),
                equipment,
            ),
        )
    }

    @Test
    fun defaultEquipment_nullWhenNothingMatches() {
        assertNull(
            BackupExerciseParse.defaultEquipmentId(null, "Нет такого", equipment),
        )
    }

    @Test
    fun weightMode_defaultsToStackWhenMissing() {
        assertEquals(WeightMode.STACK, BackupExerciseParse.weightMode(null))
        assertEquals(WeightMode.STACK, BackupExerciseParse.weightMode(" "))
        assertEquals(WeightMode.STACK, BackupExerciseParse.weightMode("NOPE"))
    }

    @Test
    fun weightMode_parsesKnownValues() {
        assertEquals(WeightMode.TOTAL, BackupExerciseParse.weightMode("TOTAL"))
        assertEquals(WeightMode.PER_SIDE, BackupExerciseParse.weightMode("PER_SIDE"))
        assertEquals(WeightMode.STACK, BackupExerciseParse.weightMode("STACK"))
    }
}
