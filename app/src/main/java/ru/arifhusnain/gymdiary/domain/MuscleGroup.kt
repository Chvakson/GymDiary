package ru.arifhusnain.gymdiary.domain

enum class MuscleGroup(val title: String) {
    CHEST("Грудь"),
    BACK("Спина"),
    LEGS("Ноги"),
    ARMS("Руки"),
    OTHER("Другое"),
}

object MuscleGroups {
    val primaryTabs: List<MuscleGroup> = listOf(
        MuscleGroup.CHEST,
        MuscleGroup.BACK,
        MuscleGroup.LEGS,
        MuscleGroup.ARMS,
    )

    fun classify(name: String): MuscleGroup {
        val n = name.lowercase()
            .replace('ё', 'е')
            .trim()
        return when {
            matches(
                n,
                "бицепс", "трицепс", "молот", "француз", "сгибание рук", "разгибание рук",
                "брусья", "кисть", "предплеч",
            ) -> MuscleGroup.ARMS
            matches(
                n,
                "грудь", "жим лежа", "бабочк", "разведен", "сведен", "кроссовер",
                "отжим", "пуловер",
            ) -> MuscleGroup.CHEST
            matches(
                n,
                "спин", "тяга", "подтягив", "гиперэкстенз", "становая", "шраг",
                "трапец",
            ) -> MuscleGroup.BACK
            matches(
                n,
                "ног", "присед", "выпад", "разгибани", "сгибани ног", "икр", "голен",
                "жим ногами", "гакк", "румынск", "ягодиц",
            ) -> MuscleGroup.LEGS
            else -> MuscleGroup.OTHER
        }
    }

    private fun matches(name: String, vararg tokens: String): Boolean =
        tokens.any { it in name }
}
