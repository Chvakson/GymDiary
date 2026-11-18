package ru.arifhusnain.gymdiary.domain

import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.local.entity.WorkoutExerciseEntity
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.repository.ProgressPoint

enum class ProgressSide { FULL, A, B }

/**
 * Progress chart mapping for normal sets and superset A/B projection.
 * B-side metrics must be read after [asSideBOnly] (A fields hold the projected values).
 */
object ProgressSets {
    fun resolveParts(we: WorkoutExerciseEntity): Pair<String, String>? {
        val a = we.partA?.trim().orEmpty()
        val b = we.partB?.trim().orEmpty()
        if (we.isSuperset || Notation.isCombinedCatalogName(we.nameSnapshot)) {
            if (a.isNotEmpty() && b.isNotEmpty()) return a to b
            Notation.splitCombinedCatalogName(we.nameSnapshot)?.let { return it }
        }
        return null
    }

    fun asSideAOnly(set: SetEntity): SetEntity = set.copy(
        bWeightKg = null,
        bLoadKind = null,
        bReps = null,
        bBarKg = null,
        bEquipmentId = null,
    )

    fun asSideBOnly(set: SetEntity): SetEntity = set.copy(
        weightKg = set.bWeightKg ?: 0.0,
        loadKind = set.bLoadKind ?: LoadKind.MACHINE,
        reps = set.bReps ?: 0,
        extraReps = null,
        addedWeightKg = null,
        barKg = set.bBarKg,
        equipmentId = set.bEquipmentId,
        bWeightKg = null,
        bLoadKind = null,
        bReps = null,
        bBarKg = null,
        bEquipmentId = null,
    )

    fun project(sets: List<SetEntity>, side: ProgressSide): List<SetEntity> = when (side) {
        ProgressSide.FULL -> sets
        ProgressSide.A -> sets.map(::asSideAOnly)
        ProgressSide.B -> sets.map(::asSideBOnly)
    }

    fun workingKg(set: SetEntity, side: ProgressSide): Double =
        if (side == ProgressSide.FULL) workingKgFull(set) else workingKgA(set)

    fun reps(set: SetEntity, side: ProgressSide): Int =
        if (side == ProgressSide.FULL) repsFull(set) else repsA(set)

    fun volumeKg(set: SetEntity, side: ProgressSide): Double =
        if (side == ProgressSide.FULL) volumeFull(set) else volumeA(set)

    fun progressPointFromSets(
        epochDay: Long,
        lineSets: List<SetEntity>,
        side: ProgressSide,
    ): ProgressPoint? {
        val projected = project(lineSets, side)
        if (projected.isEmpty()) return null
        val best = projected.maxWithOrNull(
            compareBy<SetEntity> { workingKg(it, side) }.thenBy { reps(it, side) },
        ) ?: return null
        if (
            workingKg(best, side) == 0.0 &&
            reps(best, side) == 0 &&
            projected.all { reps(it, side) == 0 }
        ) {
            return null
        }
        return ProgressPoint(
            epochDay = epochDay,
            dateLabel = Dates.format(epochDay),
            weekdayLabel = Dates.weekdayShort(epochDay),
            maxKg = workingKg(best, side),
            repsAtMax = reps(best, side),
            totalReps = projected.sumOf { reps(it, side) },
            volumeKg = projected.sumOf { volumeKg(it, side) },
            setCount = projected.size,
            setLines = Notation.formatSetLines(projected),
        )
    }

    private fun workingKgFull(set: SetEntity): Double {
        val added = set.addedWeightKg?.takeIf { it != 0.0 }
        val main = if (added != null) {
            added
        } else {
            Notation.effectiveWeightKg(set.weightKg, set.loadKind, set.barKg)
        }
        val bKind = set.bLoadKind ?: LoadKind.MACHINE
        val b = Notation.effectiveWeightKg(set.bWeightKg ?: 0.0, bKind, set.bBarKg)
        return maxOf(main, b)
    }

    private fun workingKgA(set: SetEntity): Double {
        val added = set.addedWeightKg?.takeIf { it != 0.0 }
        return if (added != null) {
            added
        } else {
            Notation.effectiveWeightKg(set.weightKg, set.loadKind, set.barKg)
        }
    }

    private fun repsFull(set: SetEntity): Int {
        val a = set.reps + (set.extraReps ?: 0)
        val b = set.bReps ?: 0
        return a + b
    }

    private fun repsA(set: SetEntity): Int = set.reps + (set.extraReps ?: 0)

    private fun volumeFull(set: SetEntity): Double {
        val added = set.addedWeightKg?.takeIf { it != 0.0 }
        val mainKg = if (added != null) {
            added
        } else {
            Notation.effectiveWeightKg(set.weightKg, set.loadKind, set.barKg)
        }
        val aReps = set.reps + (set.extraReps ?: 0)
        val bReps = set.bReps ?: 0
        val bKind = set.bLoadKind ?: LoadKind.MACHINE
        val bKg = Notation.effectiveWeightKg(set.bWeightKg ?: 0.0, bKind, set.bBarKg)
        return mainKg * aReps + bKg * bReps
    }

    private fun volumeA(set: SetEntity): Double = workingKgA(set) * repsA(set)
}
