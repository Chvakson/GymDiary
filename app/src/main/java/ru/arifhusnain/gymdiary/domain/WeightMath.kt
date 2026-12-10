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
 * - base = bar kg **or** platform/carriage kg (default **0** for machines);
 * - typed plates are doubled (**блины на сторону**) only with an explicit ×2
 *   mark ([Profile.doubleForVolume] or equipment `pair`), **except BAR** which
 *   always uses plates-per-side;
 * - without ×2: stored = base + typed plates (no ×2).
 */
object WeightMath {
    data class Profile(
        val mode: WeightMode = WeightMode.STACK,
        val doubleForVolume: Boolean = false,
        /** Exercise-level platform/carriage kg for TOTAL non-bar loads. */
        val platformKg: Double = 0.0,
    ) {
        /** Multiplier for PER_SIDE tonnage only (TOTAL already stores working total). */
        val volumeSides: Double
            get() = if (mode == WeightMode.PER_SIDE && doubleForVolume) 2.0 else 1.0

        /** ×2 mark for PER_SIDE bilateral work. */
        val showPairMark: Boolean
            get() = mode == WeightMode.PER_SIDE && doubleForVolume

        companion object {
            val DEFAULT = Profile()
        }
    }

    /**
     * Whether TOTAL input is plates **per side** (×2 into stored total).
     *
     * - BAR (or BAR load without OTHER chip): always yes.
     * - OTHER / bare TOTAL: only with [doubleForVolume] or equipment `pair` (×2).
     */
    fun doublesPlatesForTotal(
        matched: EquipmentPreset?,
        loadKind: LoadKind,
        doubleForVolume: Boolean,
    ): Boolean = when {
        matched?.kind == EquipmentKind.BAR -> true
        matched == null && loadKind == LoadKind.BAR -> true
        matched?.pair == true -> true
        doubleForVolume -> true
        else -> false
    }

    fun platesFieldLabel(platesPerSide: Boolean, useBasePlusPlates: Boolean): String = when {
        platesPerSide -> "блины/стор."
        useBasePlusPlates -> "блины, всего"
        else -> "вес"
    }

    /**
     * Base kg under the plates for TOTAL / bar load.
     *
     * - BAR chip → that bar's kg (e.g. 20); exercise [platformKg] ignored.
     * - TOTAL non-bar → [exercisePlatformKg] (per-exercise platform, default 0),
     *   never silent [defaultBarKg]. Equipment preset kg is only a fallback when
     *   exercise platform is 0 and the OTHER preset has kg > 0.
     * - STACK bar path unchanged.
     */
    fun resolveBaseKg(
        mode: WeightMode,
        matched: EquipmentPreset?,
        loadKind: LoadKind,
        barKg: Double?,
        defaultBarKg: Double,
        exercisePlatformKg: Double = 0.0,
    ): Double {
        when (matched?.kind) {
            EquipmentKind.BAR -> return matched.kg.coerceAtLeast(0.0)
            EquipmentKind.OTHER -> {
                if (mode == WeightMode.TOTAL) {
                    return totalNonBarPlatformKg(exercisePlatformKg, matched.kg)
                }
                return 0.0
            }
            null -> Unit
        }
        return when {
            mode == WeightMode.TOTAL && loadKind == LoadKind.BAR ->
                barKg?.takeIf { it > 0.0 } ?: defaultBarKg
            mode == WeightMode.TOTAL ->
                totalNonBarPlatformKg(exercisePlatformKg, barKg ?: 0.0)
            loadKind == LoadKind.BAR || barKg != null ->
                barKg?.takeIf { it > 0.0 } ?: defaultBarKg
            else -> 0.0
        }
    }

    /** Prefer exercise platform; else positive equipment/set fallback; else 0. */
    fun totalNonBarPlatformKg(exercisePlatformKg: Double, fallbackKg: Double): Double {
        val exercise = exercisePlatformKg.coerceAtLeast(0.0)
        if (exercise > 0.0) return exercise
        return fallbackKg.coerceAtLeast(0.0)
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
     * @param platesPerSide true → base + 2×typed; base only → base + typed.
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

    /** Persist ×2 for PER_SIDE (tonnage) and TOTAL (plates-per-side on machines). */
    fun normalizeDoubleForVolume(mode: WeightMode, doubleForVolume: Boolean): Boolean =
        doubleForVolume && (mode == WeightMode.PER_SIDE || mode == WeightMode.TOTAL)

    fun profileFor(
        weightMode: WeightMode,
        doubleForVolume: Boolean,
        defaultEquipment: EquipmentPreset?,
        platformKg: Double = 0.0,
    ): Profile {
        val mode = coalesceWeightMode(weightMode, defaultEquipment)
        return Profile(
            mode = mode,
            doubleForVolume = normalizeDoubleForVolume(mode, doubleForVolume),
            platformKg = platformKg.coerceAtLeast(0.0),
        )
    }
}
