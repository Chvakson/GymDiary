package ru.arifhusnain.gymdiary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WeightMode

class WeightMathTest {

    private val bar = EquipmentPreset("bar-20", "Гриф", 20.0, EquipmentKind.BAR)
    private val plates = EquipmentPreset("plates", "Блины", 0.0, EquipmentKind.OTHER, pair = false)
    private val platesPair = EquipmentPreset("plates2", "Блины", 0.0, EquipmentKind.OTHER, pair = true)

    @Test
    fun doublesPlates_barAlways() {
        assertTrue(
            WeightMath.doublesPlatesForTotal(bar, LoadKind.BAR, doubleForVolume = false),
        )
    }

    @Test
    fun doublesPlates_otherWithoutMark_false() {
        assertFalse(
            WeightMath.doublesPlatesForTotal(plates, LoadKind.MACHINE, doubleForVolume = false),
        )
    }

    @Test
    fun doublesPlates_otherWithPairOrFlag_true() {
        assertTrue(
            WeightMath.doublesPlatesForTotal(platesPair, LoadKind.MACHINE, doubleForVolume = false),
        )
        assertTrue(
            WeightMath.doublesPlatesForTotal(plates, LoadKind.MACHINE, doubleForVolume = true),
        )
    }

    @Test
    fun storedWorkingKg_otherWithoutDouble_isPlatformPlusPlates() {
        assertEquals(
            40.0,
            WeightMath.storedWorkingKg(
                typedKg = 40.0,
                baseKg = 0.0,
                useBasePlusPlates = true,
                platesPerSide = false,
            ),
            0.0,
        )
        assertEquals(
            55.0,
            WeightMath.storedWorkingKg(
                typedKg = 40.0,
                baseKg = 15.0,
                useBasePlusPlates = true,
                platesPerSide = false,
            ),
            0.0,
        )
    }

    @Test
    fun storedWorkingKg_barOrMarked_doublesPlates() {
        assertEquals(
            70.0,
            WeightMath.storedWorkingKg(
                typedKg = 25.0,
                baseKg = 20.0,
                useBasePlusPlates = true,
                platesPerSide = true,
            ),
            0.0,
        )
        assertEquals(
            50.0,
            WeightMath.storedWorkingKg(
                typedKg = 25.0,
                baseKg = 0.0,
                useBasePlusPlates = true,
                platesPerSide = true,
            ),
            0.0,
        )
    }

    @Test
    fun platesFieldLabel_matchesDoubling() {
        assertEquals("блины/стор.", WeightMath.platesFieldLabel(platesPerSide = true, useBasePlusPlates = true))
        assertEquals("блины, всего", WeightMath.platesFieldLabel(platesPerSide = false, useBasePlusPlates = true))
        assertEquals("вес", WeightMath.platesFieldLabel(platesPerSide = false, useBasePlusPlates = false))
    }

    @Test
    fun resolveBaseKg_plateMachineDefaultsToZero_notDefaultBar() {
        assertEquals(
            0.0,
            WeightMath.resolveBaseKg(
                mode = WeightMode.TOTAL,
                matched = plates,
                loadKind = LoadKind.MACHINE,
                barKg = 20.0,
                defaultBarKg = 20.0,
            ),
            0.0,
        )
    }

    @Test
    fun resolveBaseKg_prefersExercisePlatformOverEquipment() {
        val machineWithPlatform = EquipmentPreset(
            "hack",
            "Гакк",
            10.0,
            EquipmentKind.OTHER,
        )
        assertEquals(
            25.0,
            WeightMath.resolveBaseKg(
                mode = WeightMode.TOTAL,
                matched = machineWithPlatform,
                loadKind = LoadKind.MACHINE,
                barKg = null,
                defaultBarKg = 20.0,
                exercisePlatformKg = 25.0,
            ),
            0.0,
        )
        assertEquals(
            10.0,
            WeightMath.resolveBaseKg(
                mode = WeightMode.TOTAL,
                matched = machineWithPlatform,
                loadKind = LoadKind.MACHINE,
                barKg = null,
                defaultBarKg = 20.0,
                exercisePlatformKg = 0.0,
            ),
            0.0,
        )
        assertEquals(
            20.0,
            WeightMath.resolveBaseKg(
                mode = WeightMode.TOTAL,
                matched = bar,
                loadKind = LoadKind.BAR,
                barKg = 20.0,
                defaultBarKg = 20.0,
                exercisePlatformKg = 25.0,
            ),
            0.0,
        )
    }

    @Test
    fun totalNonBarPlatformKg_exerciseWins() {
        assertEquals(15.0, WeightMath.totalNonBarPlatformKg(15.0, 8.0), 0.0)
        assertEquals(8.0, WeightMath.totalNonBarPlatformKg(0.0, 8.0), 0.0)
        assertEquals(0.0, WeightMath.totalNonBarPlatformKg(0.0, 0.0), 0.0)
    }

    @Test
    fun volume_usesStoredWorkingTotal() {
        val storedNoDouble = WeightMath.storedWorkingKg(40.0, 0.0, true, platesPerSide = false)
        assertEquals(
            40.0 * 8,
            WeightMath.volumeKg(
                storedNoDouble,
                LoadKind.MACHINE,
                0.0,
                8,
                WeightMath.Profile(WeightMode.TOTAL, doubleForVolume = false),
            ),
            0.0,
        )
        val storedDouble = WeightMath.storedWorkingKg(25.0, 20.0, true, platesPerSide = true)
        assertEquals(
            70.0 * 5,
            WeightMath.volumeKg(
                storedDouble,
                LoadKind.BAR,
                20.0,
                5,
                WeightMath.Profile(WeightMode.TOTAL, doubleForVolume = false),
            ),
            0.0,
        )
    }

    @Test
    fun normalizeDoubleForVolume_allowsTotalAndPerSide() {
        assertTrue(WeightMath.normalizeDoubleForVolume(WeightMode.TOTAL, true))
        assertTrue(WeightMath.normalizeDoubleForVolume(WeightMode.PER_SIDE, true))
        assertFalse(WeightMath.normalizeDoubleForVolume(WeightMode.STACK, true))
        assertFalse(WeightMath.normalizeDoubleForVolume(WeightMode.TOTAL, false))
    }

    @Test
    fun suggestWeightMode_barDefaultsToTotal() {
        assertEquals(WeightMode.TOTAL, WeightMath.suggestWeightModeForDefaultEquipment(bar))
        assertNull(WeightMath.suggestWeightModeForDefaultEquipment(plates))
    }

    @Test
    fun coalesceWeightMode_upgradesLegacyStackWhenBarDefault() {
        assertEquals(WeightMode.TOTAL, WeightMath.coalesceWeightMode(WeightMode.STACK, bar))
        assertEquals(WeightMode.STACK, WeightMath.coalesceWeightMode(WeightMode.STACK, plates))
    }
}
