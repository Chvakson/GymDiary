package ru.arifhusnain.gymdiary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutExerciseEntity
import ru.arifhusnain.gymdiary.data.model.LoadKind

class ProgressSetsTest {

    @Test
    fun asSideBOnly_copiesBFieldsOntoA_thenClearsB() {
        val set = sampleSupersetSet(aKg = 40.0, aReps = 10, bKg = 25.0, bReps = 12)
        val projected = ProgressSets.asSideBOnly(set)
        assertEquals(25.0, projected.weightKg, 0.0)
        assertEquals(12, projected.reps)
        assertEquals(LoadKind.MACHINE, projected.loadKind)
        assertNull(projected.bWeightKg)
        assertNull(projected.bReps)
        assertNull(projected.extraReps)
        assertNull(projected.addedWeightKg)
    }

    @Test
    fun asSideAOnly_clearsBFields_keepsA() {
        val set = sampleSupersetSet(aKg = 40.0, aReps = 10, bKg = 25.0, bReps = 12)
        val projected = ProgressSets.asSideAOnly(set)
        assertEquals(40.0, projected.weightKg, 0.0)
        assertEquals(10, projected.reps)
        assertNull(projected.bWeightKg)
        assertNull(projected.bReps)
    }

    @Test
    fun progressPoint_sideB_usesProjectedAMetrics_notEmptyBFields() {
        val set = sampleSupersetSet(aKg = 40.0, aReps = 8, bKg = 30.0, bReps = 15)
        val point = ProgressSets.progressPointFromSets(
            epochDay = 20_000L,
            lineSets = listOf(set),
            side = ProgressSide.B,
        )
        assertNotNull(point)
        assertEquals(30.0, point!!.maxKg, 0.0)
        assertEquals(15, point.repsAtMax)
        assertEquals(15, point.totalReps)
        assertEquals(30.0 * 15, point.volumeKg, 0.0)
        assertEquals(1, point.setCount)
    }

    @Test
    fun progressPoint_sideA_ignoresB() {
        val set = sampleSupersetSet(aKg = 50.0, aReps = 6, bKg = 100.0, bReps = 20)
        val point = ProgressSets.progressPointFromSets(
            epochDay = 20_000L,
            lineSets = listOf(set),
            side = ProgressSide.A,
        )
        assertNotNull(point)
        assertEquals(50.0, point!!.maxKg, 0.0)
        assertEquals(6, point.repsAtMax)
        assertEquals(50.0 * 6, point.volumeKg, 0.0)
    }

    @Test
    fun progressPoint_full_sumsBothSides() {
        val set = sampleSupersetSet(aKg = 40.0, aReps = 10, bKg = 20.0, bReps = 12)
        val point = ProgressSets.progressPointFromSets(
            epochDay = 20_000L,
            lineSets = listOf(set),
            side = ProgressSide.FULL,
        )
        assertNotNull(point)
        assertEquals(40.0, point!!.maxKg, 0.0)
        assertEquals(22, point.totalReps)
        assertEquals(40.0 * 10 + 20.0 * 12, point.volumeKg, 0.0)
    }

    @Test
    fun resolveParts_prefersExplicitPartLabels() {
        val we = WorkoutExerciseEntity(
            id = "we1",
            workoutId = "w1",
            exerciseId = "ex1",
            nameSnapshot = "Ignored · Title",
            orderIndex = 0,
            isDone = false,
            notes = null,
            isSuperset = true,
            partA = "Жим",
            partB = "Разводка",
        )
        assertEquals("Жим" to "Разводка", ProgressSets.resolveParts(we))
    }

    @Test
    fun resolveParts_fallsBackToCombinedName() {
        val we = WorkoutExerciseEntity(
            id = "we1",
            workoutId = "w1",
            exerciseId = "ex1",
            nameSnapshot = "Подтягивания · Бицепс",
            orderIndex = 0,
            isDone = false,
            notes = null,
            isSuperset = true,
            partA = null,
            partB = null,
        )
        assertEquals("Подтягивания" to "Бицепс", ProgressSets.resolveParts(we))
    }

    @Test
    fun resolveParts_nullForNormalExercise() {
        val we = WorkoutExerciseEntity(
            id = "we1",
            workoutId = "w1",
            exerciseId = "ex1",
            nameSnapshot = "Присед",
            orderIndex = 0,
            isDone = false,
            notes = null,
            isSuperset = false,
        )
        assertNull(ProgressSets.resolveParts(we))
    }

    private fun sampleSupersetSet(
        aKg: Double,
        aReps: Int,
        bKg: Double,
        bReps: Int,
    ): SetEntity = SetEntity(
        id = "s1",
        workoutExerciseId = "we1",
        orderIndex = 0,
        weightKg = aKg,
        loadKind = LoadKind.BAR,
        reps = aReps,
        extraReps = null,
        addedWeightKg = null,
        note = null,
        barKg = 20.0,
        equipmentId = "bar",
        bWeightKg = bKg,
        bLoadKind = LoadKind.MACHINE,
        bReps = bReps,
        bBarKg = null,
        bEquipmentId = "cable",
    )
}
