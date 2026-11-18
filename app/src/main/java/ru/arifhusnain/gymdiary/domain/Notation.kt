package ru.arifhusnain.gymdiary.domain

import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.model.LoadKind
import java.util.Locale

object Notation {
    fun formatLine(sets: List<SetEntity>): String {
        if (sets.isEmpty()) return ""
        val parts = mutableListOf<String>()
        var prevWeight: Double? = null
        var prevKind: LoadKind? = null
        var prevAdded: Double? = null
        for (set in sets.sortedBy { it.orderIndex }) {
            if (set.bReps != null || set.bWeightKg != null) {
                parts += formatPair(set)
                prevWeight = null
                prevKind = null
                prevAdded = null
                continue
            }
            val weight = effectiveWeightKg(set.weightKg, set.loadKind, set.barKg)
            val sameLoad =
                prevWeight == weight &&
                    prevKind == set.loadKind &&
                    prevAdded == set.addedWeightKg
            val reps = formatReps(set.reps, set.extraReps)
            if (sameLoad) {
                parts += reps
            } else {
                parts += formatFirstOfGroup(
                    weight, set.loadKind, set.addedWeightKg, reps,
                )
            }
            prevWeight = weight
            prevKind = set.loadKind
            prevAdded = set.addedWeightKg
        }
        val note = sets.mapNotNull { it.note?.trim()?.takeIf { n -> n.isNotEmpty() } }.lastOrNull()
        val body = parts.joinToString(", ")
        return if (note.isNullOrBlank()) body else "$body, $note"
    }

    fun formatSetLines(sets: List<SetEntity>): List<String> {
        val lines = sets.sortedBy { it.orderIndex }.map { formatSetLine(it) }.toMutableList()
        val note = sets.mapNotNull { it.note?.trim()?.takeIf { n -> n.isNotEmpty() } }.lastOrNull()
        if (!note.isNullOrBlank()) lines += note
        return lines
    }

    fun formatSetLine(set: SetEntity): String {
        if (set.bReps != null || set.bWeightKg != null) return formatPair(set)
        return formatFirstOfGroup(
            effectiveWeightKg(set.weightKg, set.loadKind, set.barKg),
            set.loadKind,
            set.addedWeightKg,
            formatReps(set.reps, set.extraReps),
        )
    }

    private fun formatPair(set: SetEntity): String {
        val a = formatFirstOfGroup(
            effectiveWeightKg(set.weightKg, set.loadKind, set.barKg),
            set.loadKind,
            set.addedWeightKg,
            formatReps(set.reps, set.extraReps),
        )
        val bKind = set.bLoadKind ?: LoadKind.BAR
        val b = formatFirstOfGroup(
            effectiveWeightKg(set.bWeightKg ?: 0.0, bKind, set.bBarKg),
            bKind,
            null,
            formatReps(set.bReps ?: 0, null),
        )
        return "$a и $b"
    }

    /**
     * Working total for display. Older sets could keep bar/equipment selected while
     * [weightKg] stayed 0; for BAR use at least [barKg].
     */
    fun effectiveWeightKg(weightKg: Double, loadKind: LoadKind, barKg: Double?): Double {
        if (loadKind != LoadKind.BAR) return weightKg
        val bar = barKg?.takeIf { it > 0.0 } ?: return weightKg
        return maxOf(weightKg, bar)
    }

    private fun formatFirstOfGroup(
        weightKg: Double,
        loadKind: LoadKind,
        addedWeightKg: Double?,
        reps: String,
    ): String {
        val kg = formatKg(weightKg)
        val added = addedWeightKg?.takeIf { it != 0.0 }
        return when (loadKind) {
            LoadKind.BAR, LoadKind.MACHINE -> "${kg}кг на $reps"
            LoadKind.SINGLE_DUMBBELL -> "По ${kg}кг на $reps"
            LoadKind.PAIR_DUMBBELLS -> "${kg}×2 на $reps"
            LoadKind.BODYWEIGHT -> {
                if (added != null) "+${formatKg(added)}кг — $reps" else reps
            }
            LoadKind.ADDED_WEIGHT -> {
                val plus = added ?: weightKg
                "+${formatKg(plus)}кг — $reps"
            }
        }
    }

    private fun formatReps(reps: Int, extra: Int?): String =
        if (extra != null && extra > 0) "$reps+$extra" else reps.toString()

    fun formatKg(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%s", value.toString().trimEnd('0').trimEnd('.'))
        }
    }

    fun displayTemplateName(canonical: String): String =
        when (canonical) {
            "Грудь трицепс" -> "Грудь, трицепс"
            "Спина бицепс" -> "Спина, бицепс"
            "Плечи ноги" -> "Плечи, ноги"
            else -> canonical
        }

    /** Combined template/workout superset title («A · B») — not a real catalog exercise. */
    fun isCombinedCatalogName(name: String): Boolean =
        name.contains(" · ") || name.contains(" и ")

    /** Split «A · B» / «A и B» into part names; null if not a combined title. */
    fun splitCombinedCatalogName(name: String): Pair<String, String>? {
        fun split(sep: String): Pair<String, String>? {
            val parts = name.split(sep, limit = 2).map { it.trim() }
            return if (parts.size == 2 && parts[0].isNotEmpty() && parts[1].isNotEmpty()) {
                parts[0] to parts[1]
            } else {
                null
            }
        }
        return split(" · ") ?: split(" и ")
    }
}
