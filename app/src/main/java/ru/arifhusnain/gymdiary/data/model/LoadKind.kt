package ru.arifhusnain.gymdiary.data.model

enum class LoadKind {
    BAR,
    SINGLE_DUMBBELL,
    PAIR_DUMBBELLS,
    MACHINE,
    BODYWEIGHT,
    ADDED_WEIGHT,
}

fun LoadKind.labelRu(): String = when (this) {
    LoadKind.BAR -> "Снаряжение"
    LoadKind.SINGLE_DUMBBELL -> "Одна гантель"
    LoadKind.PAIR_DUMBBELLS -> "Пара гантелей"
    LoadKind.MACHINE -> "Тренажёр / блок"
    LoadKind.BODYWEIGHT, LoadKind.ADDED_WEIGHT -> "Своё тело"
}

fun LoadKind.isBodyweight(): Boolean =
    this == LoadKind.BODYWEIGHT || this == LoadKind.ADDED_WEIGHT
