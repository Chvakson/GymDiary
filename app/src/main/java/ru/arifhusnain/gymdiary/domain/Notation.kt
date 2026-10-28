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
            val sameLoad =
                prevWeight == set.weightKg &&
                    prevKind == set.loadKind &&
                    prevAdded == set.addedWeightKg
            val reps = formatReps(set)
            if (sameLoad) {
                parts += reps
            } else {
                parts += formatFirstOfGroup(set, reps)
            }
            prevWeight = set.weightKg
            prevKind = set.loadKind
            prevAdded = set.addedWeightKg
        }
        val note = sets.mapNotNull { it.note?.trim()?.takeIf { n -> n.isNotEmpty() } }.lastOrNull()
        val body = parts.joinToString(", ")
        return if (note.isNullOrBlank()) body else "$body, $note"
    }

    private fun formatFirstOfGroup(set: SetEntity, reps: String): String {
        val kg = formatKg(set.weightKg)
        val added = set.addedWeightKg?.takeIf { it != 0.0 }
        return when (set.loadKind) {
            LoadKind.BAR -> "${kg}кг на $reps"
            LoadKind.SINGLE_DUMBBELL -> "По ${kg}кг на $reps"
            LoadKind.PAIR_DUMBBELLS -> "${kg}×2 на $reps"
            LoadKind.BODYWEIGHT -> {
                if (added != null) "+${formatKg(added)}кг — $reps" else reps
            }
            LoadKind.ADDED_WEIGHT -> {
                val plus = added ?: set.weightKg
                "+${formatKg(plus)}кг — $reps"
            }
        }
    }

    private fun formatReps(set: SetEntity): String {
        val extra = set.extraReps
        return if (extra != null && extra > 0) "${set.reps}+$extra" else set.reps.toString()
    }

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
}
