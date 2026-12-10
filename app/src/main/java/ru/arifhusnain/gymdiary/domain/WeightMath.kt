package ru.arifhusnain.gymdiary.domain

import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WeightMode

/**
 * Working-weight / tonnage helpers for [WeightMode].
 *
 * Stored [SetEntity.weightKg] is always the **working** load shown on charts
 * (for TOTAL: bar + both sides' plates; for PER_SIDE/STACK: the typed value).
 */
object WeightMath {
    data class Profile(
        val mode: WeightMode = WeightMode.STACK,
        val doubleForVolume: Boolean = false,
    ) {
        /** Multiplier applied to working kg when computing volume. */
        val volumeSides: Double
            get() = if (mode == WeightMode.PER_SIDE && doubleForVolume) 2.0 else 1.0

        /** Show ×2 affordance in set UI / notation for bilateral per-side work. */
        val showPairMark: Boolean
            get() = mode == WeightMode.PER_SIDE && doubleForVolume

        /** TOTAL mode with a bar: typed field is plates per side. */
        fun platesPerSideInput(useBar: Boolean): Boolean =
            mode == WeightMode.TOTAL && useBar

        companion object {
            val DEFAULT = Profile()
        }
    }

    fun platesPerSideKg(totalWorkingKg: Double, barKg: Double): Double {
        val bar = barKg.coerceAtLeast(0.0)
        return ((totalWorkingKg - bar).coerceAtLeast(0.0)) / 2.0
    }

    fun totalFromPlatesPerSide(platesPerSideKg: Double, barKg: Double): Double =
        barKg.coerceAtLeast(0.0) + platesPerSideKg.coerceAtLeast(0.0) * 2.0

    fun workingKg(weightKg: Double, loadKind: LoadKind, barKg: Double?): Double =
        Notation.effectiveWeightKg(weightKg, loadKind, barKg)

    fun volumeKg(
        weightKg: Double,
        loadKind: LoadKind,
        barKg: Double?,
        reps: Int,
        profile: Profile,
    ): Double {
        if (reps <= 0) return 0.0
        return workingKg(weightKg, loadKind, barKg) * profile.volumeSides * reps
    }

    /**
     * Catalog profile wins. Legacy sets without a catalog mode keep STACK
     * (volume = working × reps) even if [LoadKind.PAIR_DUMBBELLS] — ×2 is opt-in
     * via [Profile.doubleForVolume] so historical charts stay stable.
     */
    fun resolveProfile(profile: Profile?): Profile = profile ?: Profile.DEFAULT

    /**
     * When the user picks a default equipment preset, optionally suggest a
     * [WeightMode]. Bar → [WeightMode.TOTAL]; other / clear → null (keep current).
     */
    fun suggestWeightModeForDefaultEquipment(preset: EquipmentPreset?): WeightMode? =
        when (preset?.kind) {
            EquipmentKind.BAR -> WeightMode.TOTAL
            else -> null
        }
}
