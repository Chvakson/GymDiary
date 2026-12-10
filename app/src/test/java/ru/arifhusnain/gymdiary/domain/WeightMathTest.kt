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

    private val totalProfile = WeightMath.Profile(WeightMode.TOTAL)
    private val stackProfile = WeightMath.Profile(WeightMode.STACK)

    @Test
    fun platesPerSide_roundTripsThroughTotal() {
        val bar = 20.0
        val plates = 25.0
        val total = WeightMath.totalFromPlatesPerSide(plates, bar)
        assertEquals(70.0, total, 0.0)
        assertEquals(25.0, WeightMath.platesPerSideKg(total, bar), 0.0)
    }

    @Test
    fun platesPerSide_zeroWhenOnlyBar() {
        assertEquals(0.0, WeightMath.platesPerSideKg(20.0, 20.0), 0.0)
        assertEquals(20.0, WeightMath.totalFromPlatesPerSide(0.0, 20.0), 0.0)
    }

    @Test
    fun storedWorkingKg_totalModeDoublesPlatesAndAddsBar() {
        assertEquals(
            70.0,
            WeightMath.storedWorkingKg(
                typedKg = 25.0,
                barKg = 20.0,
                useBar = true,
                profile = totalProfile,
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
                barKg = 20.0,
                useBar = true,
                profile = stackProfile,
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
                barKg = 20.0,
                useBar = true,
                profile = totalProfile,
            ),
            0.0,
        )
    }

    @Test
    fun workingKg_andVolume_useStoredTotalNotPlatesPerSide() {
        // Stored working total for 25kg/side + 20kg bar.
        val stored = WeightMath.storedWorkingKg(25.0, 20.0, useBar = true, totalProfile)
        assertEquals(70.0, WeightMath.workingKg(stored, LoadKind.BAR, 20.0), 0.0)
        assertEquals(
            70.0 * 5,
            WeightMath.volumeKg(stored, LoadKind.BAR, 20.0, 5, totalProfile),
            0.0,
        )
    }

    @Test
    fun volume_stackUsesWorkingTimesReps() {
        val profile = WeightMath.Profile(WeightMode.STACK, doubleForVolume = false)
        assertEquals(
            50.0 * 10,
            WeightMath.volumeKg(50.0, LoadKind.MACHINE, null, 10, profile),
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
    fun volume_perSideUnilateralDoesNotDouble() {
        val profile = WeightMath.Profile(WeightMode.PER_SIDE, doubleForVolume = false)
        assertEquals(
            30.0 * 8,
            WeightMath.volumeKg(30.0, LoadKind.SINGLE_DUMBBELL, null, 8, profile),
            0.0,
        )
    }

    @Test
    fun volume_totalUsesStoredWorkingWeight() {
        val profile = WeightMath.Profile(WeightMode.TOTAL, doubleForVolume = true)
        assertEquals(
            100.0 * 5,
            WeightMath.volumeKg(100.0, LoadKind.BAR, 20.0, 5, profile),
            0.0,
        )
    }

    @Test
    fun profile_showPairMarkOnlyForBilateralPerSide() {
        assertTrue(WeightMath.Profile(WeightMode.PER_SIDE, true).showPairMark)
        assertFalse(WeightMath.Profile(WeightMode.PER_SIDE, false).showPairMark)
        assertFalse(WeightMath.Profile(WeightMode.STACK, true).showPairMark)
        assertFalse(WeightMath.Profile(WeightMode.TOTAL, true).showPairMark)
    }

    @Test
    fun platesPerSideInput_onlyForTotalWithBar() {
        val total = WeightMath.Profile(WeightMode.TOTAL)
        assertTrue(total.platesPerSideInput(useBar = true))
        assertFalse(total.platesPerSideInput(useBar = false))
        assertFalse(WeightMath.Profile(WeightMode.STACK).platesPerSideInput(true))
    }

    @Test
    fun totalMode_alwaysUsesBarInput() {
        val total = WeightMath.Profile(WeightMode.TOTAL)
        assertTrue(
            total.usesBarInput(
                equipmentIsBar = false,
                loadKindIsBar = false,
                hasBarKg = false,
            ),
        )
    }

    @Test
    fun suggestWeightMode_barDefaultsToTotal() {
        val bar = EquipmentPreset("bar-20", "Гриф", 20.0, EquipmentKind.BAR)
        assertEquals(WeightMode.TOTAL, WeightMath.suggestWeightModeForDefaultEquipment(bar))
    }

    @Test
    fun suggestWeightMode_otherOrClearDoesNotOverride() {
        val other = EquipmentPreset("db", "Гантель", 0.0, EquipmentKind.OTHER, pair = true)
        assertNull(WeightMath.suggestWeightModeForDefaultEquipment(other))
        assertNull(WeightMath.suggestWeightModeForDefaultEquipment(null))
    }

    @Test
    fun coalesceWeightMode_upgradesLegacyStackWhenBarDefault() {
        val bar = EquipmentPreset("bar-20", "Гриф", 20.0, EquipmentKind.BAR)
        assertEquals(
            WeightMode.TOTAL,
            WeightMath.coalesceWeightMode(WeightMode.STACK, bar),
        )
        assertEquals(
            WeightMode.PER_SIDE,
            WeightMath.coalesceWeightMode(WeightMode.PER_SIDE, bar),
        )
        assertEquals(
            WeightMode.STACK,
            WeightMath.coalesceWeightMode(WeightMode.STACK, null),
        )
    }
}
