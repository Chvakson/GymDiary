package ru.arifhusnain.gymdiary.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter

object Dates {
    private val ui: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yy")

    fun format(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(ui)

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()
}
