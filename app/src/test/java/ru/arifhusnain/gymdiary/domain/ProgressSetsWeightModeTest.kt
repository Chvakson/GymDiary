package ru.arifhusnain.gymdiary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WeightMode

class ProgressSetsWeightModeTest {

    @Test
    fun progressPoint_totalMode_barPlatesPerSide_usesStoredWorkingTotal() {
        // 25kg plates/side + 20kg bar → stored working total 70.
        val stored = WeightMath.storedWorkingKg(
            typedKg = 25.0,
            baseKg = 20.0,
            useBasePlusPlates = true,
            platesPerSide = true,
        )
        val set = SetEntity(
            id = "s1",
            workoutExerciseId = "we1",
            orderIndex = 0,
            weightKg = stored,
            loadKind = LoadKind.BAR,
            reps = 8,
            extraReps = null,
            addedWeightKg = null,
            note = null,
            barKg = 20.0,
        )
        val point = ProgressSets.progressPointFromSets(
            epochDay = 20_000L,
            lineSets = listOf(set),
            side = ProgressSide.FULL,
            profileA = WeightMath.Profile(WeightMode.TOTAL),
        )
        assertNotNull(point)
        assertEquals(70.0, point!!.maxKg, 0.0)
        assertEquals(70.0 * 8, point.volumeKg, 0.0)
        assertTrue(point.setLines.any { it.startsWith("70кг") })
    }

    @Test
    fun progressPoint_totalMode_otherWithoutDouble_noPlateMultiply() {
        val stored = WeightMath.storedWorkingKg(
            typedKg = 40.0,
            baseKg = 0.0,
            useBasePlusPlates = true,
            platesPerSide = false,
        )
        val set = SetEntity(
            id = "s1",
            workoutExerciseId = "we1",
            orderIndex = 0,
            weightKg = stored,
            loadKind = LoadKind.MACHINE,
            reps = 10,
            extraReps = null,
            addedWeightKg = null,
            note = null,
            barKg = 0.0,
        )
        val point = ProgressSets.progressPointFromSets(
            epochDay = 20_000L,
            lineSets = listOf(set),
            side = ProgressSide.FULL,
            profileA = WeightMath.Profile(WeightMode.TOTAL, doubleForVolume = false),
        )
        assertNotNull(point)
        assertEquals(40.0, point!!.maxKg, 0.0)
        assertEquals(40.0 * 10, point.volumeKg, 0.0)
        assertTrue(point.setLines.any { it.startsWith("40кг") })
    }

    @Test
    fun progressPoint_perSideDouble_multipliesVolumeNotMaxKg() {
        val set = SetEntity(
            id = "s1",
            workoutExerciseId = "we1",
            orderIndex = 0,
            weightKg = 22.0,
            loadKind = LoadKind.PAIR_DUMBBELLS,
            reps = 10,
            extraReps = null,
            addedWeightKg = null,
            note = null,
        )
        val profile = WeightMath.Profile(WeightMode.PER_SIDE, doubleForVolume = true)
        val point = ProgressSets.progressPointFromSets(
            epochDay = 20_000L,
            lineSets = listOf(set),
            side = ProgressSide.FULL,
            profileA = profile,
        )
        assertNotNull(point)
        assertEquals(22.0, point!!.maxKg, 0.0)
        assertEquals(22.0 * 2 * 10, point.volumeKg, 0.0)
    }

    @Test
    fun progressPoint_defaultStack_keepsLegacyVolume() {
        val set = SetEntity(
            id = "s1",
            workoutExerciseId = "we1",
            orderIndex = 0,
            weightKg = 22.0,
            loadKind = LoadKind.PAIR_DUMBBELLS,
            reps = 10,
            extraReps = null,
            addedWeightKg = null,
            note = null,
        )
        val point = ProgressSets.progressPointFromSets(
            epochDay = 20_000L,
            lineSets = listOf(set),
            side = ProgressSide.FULL,
        )
        assertNotNull(point)
        assertEquals(22.0 * 10, point!!.volumeKg, 0.0)
    }

    @Test
    fun progressPoint_sideB_usesProvidedProfileAsAAfterProjection() {
        val set = SetEntity(
            id = "s1",
            workoutExerciseId = "we1",
            orderIndex = 0,
            weightKg = 40.0,
            loadKind = LoadKind.BAR,
            reps = 8,
            extraReps = null,
            addedWeightKg = null,
            note = null,
            barKg = 20.0,
            bWeightKg = 15.0,
            bLoadKind = LoadKind.MACHINE,
            bReps = 12,
        )
        val profileB = WeightMath.Profile(WeightMode.PER_SIDE, doubleForVolume = true)
        val point = ProgressSets.progressPointFromSets(
            epochDay = 20_000L,
            lineSets = listOf(set),
            side = ProgressSide.B,
            profileA = profileB,
        )
        assertNotNull(point)
        assertEquals(15.0, point!!.maxKg, 0.0)
        assertEquals(15.0 * 2 * 12, point.volumeKg, 0.0)
    }
}
