package ru.arifhusnain.gymdiary.data.model

enum class EquipmentKind {
    BAR,
    OTHER,
}

data class EquipmentPreset(
    val id: String,
    val name: String,
    val kg: Double = 0.0,
    val kind: EquipmentKind = EquipmentKind.BAR,
    val pair: Boolean = false,
) {
    fun chipLabel(): String {
        val base = nameLabel()
        return if (kind == EquipmentKind.OTHER && pair) "$base ×2" else base
    }

    /** Name/kg without the ×2 suffix (for layouts that place ×2 separately). */
    fun nameLabel(): String {
        val n = name.trim()
        if (kind == EquipmentKind.OTHER) {
            val base = n.ifEmpty { "Снаряд" }
            // Optional platform/carriage weight for plate-loaded machines.
            return if (kg > 0.0) "$base ${kg.toDisplay()} кг" else base
        }
        val kgText = "${kg.toDisplay()} кг"
        return if (n.isEmpty() || n == kgText) kgText else "$n $kgText"
    }
}

private fun Double.toDisplay(): String =
    if (this == toLong().toDouble()) toLong().toString() else toString().trimEnd('0').trimEnd('.')
