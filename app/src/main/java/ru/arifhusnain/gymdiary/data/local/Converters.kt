package ru.arifhusnain.gymdiary.data.local

import androidx.room.TypeConverter
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WorkoutStatus

class Converters {
    @TypeConverter
    fun loadKindToString(value: LoadKind?): String? = value?.name

    @TypeConverter
    fun stringToLoadKind(value: String?): LoadKind? =
        value?.let { runCatching { LoadKind.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun statusToString(value: WorkoutStatus): String = value.name

    @TypeConverter
    fun stringToStatus(value: String): WorkoutStatus = WorkoutStatus.valueOf(value)
}
