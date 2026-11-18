package ru.arifhusnain.gymdiary.domain

import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.model.LoadKind

/** When a set edit should start the between-sets rest timer. */
object RestSets {
    fun isReady(set: SetEntity, isSuperset: Boolean): Boolean {
        val aReady = sideReady(
            weightKg = set.weightKg,
            loadKind = set.loadKind,
            barKg = set.barKg,
            reps = set.reps,
            extraReps = set.extraReps,
        )
        if (!isSuperset) return aReady
        val bReady = sideReady(
            weightKg = set.bWeightKg ?: 0.0,
            loadKind = set.bLoadKind ?: LoadKind.MACHINE,
            barKg = set.bBarKg,
            reps = set.bReps ?: 0,
            extraReps = null,
        )
        return aReady && bReady
    }

    /**
     * Side counts as logged when it has reps, or a typed weight beyond an empty bar
     * (default bar-alone with 0 reps does not start rest).
     */
    private fun sideReady(
        weightKg: Double,
        loadKind: LoadKind,
        barKg: Double?,
        reps: Int,
        extraReps: Int?,
    ): Boolean {
        if (reps > 0 || (extraReps != null && extraReps > 0)) return true
        return when (loadKind) {
            LoadKind.BAR -> weightKg > (barKg ?: 0.0) + 1e-6
            LoadKind.BODYWEIGHT, LoadKind.ADDED_WEIGHT -> false
            else -> weightKg > 0.0
        }
    }
}
