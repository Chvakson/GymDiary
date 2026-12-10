package ru.arifhusnain.gymdiary.data.model

/**
 * How working weight is entered and how volume (tonnage) is derived for an exercise.
 *
 * - [TOTAL]: bar/platform + plates. Non-bar base prefers [ExerciseEntity.platformKg]
 *   (else equipment platform kg, default 0). Plates are doubled (per side) only with
 *   ×2 ([ExerciseEntity.doubleForVolume] or equipment pair), except BAR which always
 *   uses plates-per-side. Stored weight is always the working total.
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
    WeightMode.TOTAL ->
        "Гриф: блины/стор. → гриф+2×. Тренажёр: вес платформы упражнения + блины; без ×2 — блины всего, с ×2 — на сторону."
    WeightMode.PER_SIDE -> "Пишем вес одной руки/ноги; тоннаж можно ×2"
    WeightMode.STACK -> "Показание стека без суммирования"
}
