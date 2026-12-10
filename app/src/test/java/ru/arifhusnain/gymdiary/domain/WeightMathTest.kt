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
    private val machine = EquipmentPreset("leg-press", "Жим ногами", 0.0, EquipmentKind.OTHER)
    private val machineWithPlatform =
        EquipmentPreset("hack", "Гакк", 15.0, EquipmentKind.OTHER)

    @Test
    fun platesPerSide_roundTripsThroughTotal() {
        val base = 20.0
        val plates = 25.0
        val total = WeightMath.totalFromPlatesPerSide(plates, base)
        assertEquals(70.0, total, 0.0)
        assertEquals(25.0, WeightMath.platesPerSideKg(total, base), 0.0)
    }

    @Test
    fun resolveBaseKg_barUsesBarWeight() {
        assertEquals(
            20.0,
            WeightMath.resolveBaseKg(
                mode = WeightMode.TOTAL,
                matched = bar,
                loadKind = LoadKind.BAR,
                barKg = 20.0,
                defaultBarKg = 20.0,
            ),
            0.0,
        )
    }

    @Test
    fun resolveBaseKg_plateMachineDefaultsToZero_notDefaultBar() {
        assertEquals(
            0.0,
            WeightMath.resolveBaseKg(
                mode = WeightMode.TOTAL,
                matched = machine,
                loadKind = LoadKind.MACHINE,
                barKg = 20.0, // leftover bar must not win over OTHER chip
                defaultBarKg = 20.0,
            ),
            0.0,
        )
    }

    @Test
    fun resolveBaseKg_plateMachineUsesPlatformPreset() {
        assertEquals(
            15.0,
            WeightMath.resolveBaseKg(
                mode = WeightMode.TOTAL,
                matched = machineWithPlatform,
                loadKind = LoadKind.MACHINE,
                barKg = null,
                defaultBarKg = 20.0,
            ),
            0.0,
        )
    }

    @Test
    fun storedWorkingKg_totalWithZeroPlatform_isJustDoublePlates() {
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
    fun storedWorkingKg_totalWithBar_doublesPlatesAndAddsBar() {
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
    }

    @Test
    fun storedWorkingKg_stackBarAddsPlatesWithoutDoubling() {
        assertEquals(
            45.0,
            WeightMath.storedWorkingKg(
                typedKg = 25.0,
                baseKg = 20.0,
                useBasePlusPlates = true,
                platesPerSide = false,
            ),
            0.0,
        )
    }

    @Test
    fun typedKgFromStored_totalShowsPlatesPerSideOnlyInInput() {
        assertEquals(
            25.0,
            WeightMath.typedKgFromStored(
                storedWorkingKg = 70.0,
                baseKg = 20.0,
                useBasePlusPlates = true,
                platesPerSide = true,
            ),
            0.0,
        )
    }

    @Test
    fun workingKg_andVolume_useStoredTotalNotPlatesPerSide() {
        val stored = WeightMath.storedWorkingKg(25.0, 20.0, useBasePlusPlates = true, platesPerSide = true)
        assertEquals(70.0, WeightMath.workingKg(stored, LoadKind.BAR, 20.0), 0.0)
        assertEquals(
            70.0 * 5,
            WeightMath.volumeKg(stored, LoadKind.BAR, 20.0, 5, WeightMath.Profile(WeightMode.TOTAL)),
            0.0,
        )
    }

    @Test
    fun volume_machineTotal_usesStoredWorkingWithoutExtraBar() {
        val stored = WeightMath.storedWorkingKg(20.0, 0.0, useBasePlusPlates = true, platesPerSide = true)
        assertEquals(40.0, stored, 0.0)
        assertEquals(
            40.0 * 10,
            WeightMath.volumeKg(
                stored,
                LoadKind.MACHINE,
                0.0,
                10,
                WeightMath.Profile(WeightMode.TOTAL),
            ),
            0.0,
        )
    }

    @Test
    fun volume_perSideDoublesWhenEnabled() {
        val profile = WeightMath.Profile(WeightMode.PER_SIDE, doubleForVolume = true)
        assertEquals(
            20.0 * 2 * 12,
            WeightMath.volumeKg(20.0, LoadKind.PAIR_DUMBBELLS, null, 12, profile),
            0.0,
        )
    }

    @Test
    fun usesBasePlusPlates_totalAlways_stackOnlyForBar() {
        assertTrue(
            WeightMath.usesBasePlusPlates(
                WeightMode.TOTAL,
                matched = machine,
                loadKind = LoadKind.MACHINE,
                barKg = null,
            ),
        )
        assertFalse(
            WeightMath.usesBasePlusPlates(
                WeightMode.STACK,
                matched = machine,
                loadKind = LoadKind.MACHINE,
                barKg = null,
            ),
        )
        assertTrue(
            WeightMath.usesBasePlusPlates(
                WeightMode.STACK,
                matched = bar,
                loadKind = LoadKind.BAR,
                barKg = 20.0,
            ),
        )
    }

    @Test
    fun suggestWeightMode_barDefaultsToTotal() {
        assertEquals(WeightMode.TOTAL, WeightMath.suggestWeightModeForDefaultEquipment(bar))
    }

    @Test
    fun suggestWeightMode_otherOrClearDoesNotOverride() {
        assertNull(WeightMath.suggestWeightModeForDefaultEquipment(machine))
        assertNull(WeightMath.suggestWeightModeForDefaultEquipment(null))
    }

    @Test
    fun coalesceWeightMode_upgradesLegacyStackWhenBarDefault() {
        assertEquals(WeightMode.TOTAL, WeightMath.coalesceWeightMode(WeightMode.STACK, bar))
        assertEquals(WeightMode.PER_SIDE, WeightMath.coalesceWeightMode(WeightMode.PER_SIDE, bar))
        assertEquals(WeightMode.STACK, WeightMath.coalesceWeightMode(WeightMode.STACK, machine))
    }
}
