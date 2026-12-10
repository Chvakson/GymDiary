package ru.arifhusnain.gymdiary.data.model

/**
 * How working weight is entered and how volume (tonnage) is derived for an exercise.
 *
 * - [TOTAL]: bar/platform + plates; UI enters plates **per side**, stored total =
 *   bar + 2 × plates. Volume uses the stored total.
 * - [PER_SIDE]: one hand/leg (dumbbell, cable). Displayed weight is per side;
 *   volume may ×2 when [ExerciseEntity.doubleForVolume] is true.
 * - [STACK]: machine stack reading as-is; no doubling, no bar math.
 */
enum class WeightMode {
    TOTAL,
    PER_SIDE,
    STACK,
}

fun WeightMode.labelRu(): String = when (this) {
    WeightMode.TOTAL -> "Суммарный (гриф + блины)"
    WeightMode.PER_SIDE -> "На сторону"
    WeightMode.STACK -> "Стек"
}

fun WeightMode.hintRu(): String = when (this) {
    WeightMode.TOTAL -> "В подходе «вес» — блины на сторону; итого = гриф + 2×блины"
    WeightMode.PER_SIDE -> "Пишем вес одной руки/ноги; тоннаж можно ×2"
    WeightMode.STACK -> "Показание стека без суммирования"
}
