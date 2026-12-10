package ru.arifhusnain.gymdiary.data.backup

import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.WeightMode
import ru.arifhusnain.gymdiary.domain.MuscleGroup

/** Field resolution for backup exercise / template exercise JSON. */
object BackupExerciseParse {
    fun muscleGroup(raw: String?): String =
        raw?.takeIf { it.isNotBlank() } ?: MuscleGroup.OTHER.name

    /** Missing / unknown → [WeightMode.STACK] (legacy tonnage behaviour). */
    fun weightMode(raw: String?): WeightMode =
        raw?.takeIf { it.isNotBlank() }
            ?.let { runCatching { WeightMode.valueOf(it) }.getOrNull() }
            ?: WeightMode.STACK

    /**
     * Prefer a known equipment id; if id is unknown but equipment list is empty keep id;
     * else resolve by [defaultEquipmentName] (name or chip label); else fall back to raw id.
     */
    fun defaultEquipmentId(
        byId: String?,
        byName: String?,
        equipment: List<EquipmentPreset>,
    ): String? {
        return when {
            byId != null && equipment.any { it.id == byId } -> byId
            byId != null && equipment.isEmpty() -> byId
            !byName.isNullOrBlank() -> equipment.find {
                it.name.equals(byName, ignoreCase = true) ||
                    it.chipLabel().equals(byName, ignoreCase = true)
            }?.id
            else -> byId
        }
    }
}
