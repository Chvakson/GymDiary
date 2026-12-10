package ru.arifhusnain.gymdiary.domain

import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WeightMode

/**
 * Working-weight / tonnage helpers for [WeightMode].
 *
 * Stored [SetEntity.weightKg] is always the **working total** shown on charts,
 * history and tonnage.
 *
 * For [WeightMode.TOTAL]:
 * - typed field = plates **per side** (input only);
 * - base = bar kg **or** platform/carriage kg (default **0** for machines — never
 *   silently the default Olympic bar);
 * - stored = base + 2 × plates.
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

        /** TOTAL: plates-per-side + base (bar or platform). */
        fun usesPlatesPerSideTotal(): Boolean = mode == WeightMode.TOTAL

        companion object {
            val DEFAULT = Profile()
        }
    }

    /**
     * Base kg under the plates for TOTAL / bar load.
     *
     * - BAR chip → that bar's kg (e.g. 20).
     * - OTHER chip (plate-loaded machine) → preset platform kg, default **0**
     *   (never [defaultBarKg]).
     * - TOTAL with no chip: BAR load keeps bar / default bar; otherwise 0.
     * - STACK bar path unchanged.
     */
    fun resolveBaseKg(
        mode: WeightMode,
        matched: EquipmentPreset?,
        loadKind: LoadKind,
        barKg: Double?,
        defaultBarKg: Double,
    ): Double {
        when (matched?.kind) {
            EquipmentKind.BAR -> return matched.kg.coerceAtLeast(0.0)
            EquipmentKind.OTHER -> {
                // Plate-loaded machine / carriage: optional platform, default 0.
                if (mode == WeightMode.TOTAL) return matched.kg.coerceAtLeast(0.0)
                return 0.0
            }
            null -> Unit
        }
        return when {
            mode == WeightMode.TOTAL && loadKind == LoadKind.BAR ->
                barKg?.takeIf { it > 0.0 } ?: defaultBarKg
            mode == WeightMode.TOTAL ->
                barKg?.coerceAtLeast(0.0) ?: 0.0
            loadKind == LoadKind.BAR || barKg != null ->
                barKg?.takeIf { it > 0.0 } ?: defaultBarKg
            else -> 0.0
        }
    }

    /** Whether the set UI adds a base (bar/platform) to typed plates. */
    fun usesBasePlusPlates(
        mode: WeightMode,
        matched: EquipmentPreset?,
        loadKind: LoadKind,
        barKg: Double?,
    ): Boolean {
        if (mode == WeightMode.TOTAL) return true
        return matched?.kind == EquipmentKind.BAR ||
            (matched == null && (loadKind == LoadKind.BAR || barKg != null))
    }

    fun platesPerSideKg(totalWorkingKg: Double, baseKg: Double): Double {
        val base = baseKg.coerceAtLeast(0.0)
        return ((totalWorkingKg - base).coerceAtLeast(0.0)) / 2.0
    }

    fun totalFromPlatesPerSide(platesPerSideKg: Double, baseKg: Double): Double =
        baseKg.coerceAtLeast(0.0) + platesPerSideKg.coerceAtLeast(0.0) * 2.0

    /**
     * Convert the set editor typed value into the stored working total.
     * @param platesPerSide true → TOTAL (base + 2×typed); with base only → base + typed.
     */
    fun storedWorkingKg(
        typedKg: Double,
        baseKg: Double,
        useBasePlusPlates: Boolean,
        platesPerSide: Boolean,
    ): Double {
        val typed = typedKg.coerceAtLeast(0.0)
        val base = baseKg.coerceAtLeast(0.0)
        return when {
            !useBasePlusPlates -> typed
            platesPerSide -> totalFromPlatesPerSide(typed, base)
            else -> base + typed
        }
    }

    /** Typed field value from a stored working total. */
    fun typedKgFromStored(
        storedWorkingKg: Double,
        baseKg: Double,
        useBasePlusPlates: Boolean,
        platesPerSide: Boolean,
    ): Double {
        val base = baseKg.coerceAtLeast(0.0)
        return when {
            !useBasePlusPlates -> storedWorkingKg.coerceAtLeast(0.0)
            platesPerSide -> platesPerSideKg(storedWorkingKg, base)
            else -> (storedWorkingKg - base).coerceAtLeast(0.0)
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

    fun resolveProfile(profile: Profile?): Profile = profile ?: Profile.DEFAULT

    fun suggestWeightModeForDefaultEquipment(preset: EquipmentPreset?): WeightMode? =
        when (preset?.kind) {
            EquipmentKind.BAR -> WeightMode.TOTAL
            else -> null
        }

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
