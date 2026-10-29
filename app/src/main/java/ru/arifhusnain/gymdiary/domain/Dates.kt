package ru.arifhusnain.gymdiary.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object Dates {
    private val ui: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yy")
    private val file: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yy")

    fun format(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(ui)

    fun fileStamp(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(file)

    fun weekdayIndex(epochDay: Long): Int =
        LocalDate.ofEpochDay(epochDay).dayOfWeek.value

    fun weekdayShort(epochDay: Long): String =
        when (LocalDate.ofEpochDay(epochDay).dayOfWeek) {
            DayOfWeek.MONDAY -> "ПН"
            DayOfWeek.TUESDAY -> "ВТ"
            DayOfWeek.WEDNESDAY -> "СР"
            DayOfWeek.THURSDAY -> "ЧТ"
            DayOfWeek.FRIDAY -> "ПТ"
            DayOfWeek.SATURDAY -> "СБ"
            DayOfWeek.SUNDAY -> "ВС"
        }

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()
}
