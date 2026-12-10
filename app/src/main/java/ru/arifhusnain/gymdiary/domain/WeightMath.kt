package ru.arifhusnain.gymdiary.domain

import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WeightMode

/**
 * Working-weight / tonnage helpers for [WeightMode].
 *
 * Stored [SetEntity.weightKg] is always the **working total** shown on charts,
 * history and tonnage (for TOTAL: bar + both sides' plates; for PER_SIDE/STACK:
 * the typed value). The TOTAL «блины/стор.» field is input-only — never stored
 * or shown as the approach weight.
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

        /**
         * TOTAL always uses bar + plates-per-side input (even before a bar chip
         * is chosen — fall back to the default bar kg).
         */
        fun usesBarInput(equipmentIsBar: Boolean, loadKindIsBar: Boolean, hasBarKg: Boolean): Boolean =
            mode == WeightMode.TOTAL || equipmentIsBar || loadKindIsBar || hasBarKg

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

    /**
     * Convert the set editor typed value into the stored working total.
     * For TOTAL + bar: typed = plates per side → bar + 2×plates.
     * For plain bar (STACK): typed = all plates combined → bar + plates.
     * Otherwise: typed is the working weight as-is.
     */
    fun storedWorkingKg(
        typedKg: Double,
        barKg: Double,
        useBar: Boolean,
        profile: Profile,
    ): Double {
        val typed = typedKg.coerceAtLeast(0.0)
        val bar = barKg.coerceAtLeast(0.0)
        return when {
            profile.platesPerSideInput(useBar) -> totalFromPlatesPerSide(typed, bar)
            useBar -> bar + typed
            else -> typed
        }
    }

    /** Typed field value from a stored working total. */
    fun typedKgFromStored(
        storedWorkingKg: Double,
        barKg: Double,
        useBar: Boolean,
        profile: Profile,
    ): Double {
        val bar = barKg.coerceAtLeast(0.0)
        return when {
            profile.platesPerSideInput(useBar) -> platesPerSideKg(storedWorkingKg, bar)
            useBar -> (storedWorkingKg - bar).coerceAtLeast(0.0)
            else -> storedWorkingKg.coerceAtLeast(0.0)
        }
    }

    /** Working kg for display / records / tonnage (never plates-per-side alone). */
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

    /**
     * Legacy migration aid: STACK + default bar equipment → TOTAL.
     * Does not override an explicit PER_SIDE / TOTAL choice.
     */
    fun coalesceWeightMode(current: WeightMode, preset: EquipmentPreset?): WeightMode {
        if (current != WeightMode.STACK) return current
        return suggestWeightModeForDefaultEquipment(preset) ?: current
    }

    fun profileFor(
        weightMode: WeightMode,
        doubleForVolume: Boolean,
        defaultEquipment: EquipmentPreset?,
    ): Profile {
        val mode = coalesceWeightMode(weightMode, defaultEquipment)
        return Profile(
            mode = mode,
            doubleForVolume = mode == WeightMode.PER_SIDE && doubleForVolume,
        )
    }
}
