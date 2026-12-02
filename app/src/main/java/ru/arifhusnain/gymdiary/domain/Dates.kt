package ru.arifhusnain.gymdiary.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Dates {
    private val ui: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yy")
    private val file: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yy")
    private val clock: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    fun format(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(ui)

    /** Local wall-clock time for a millis instant, e.g. "18:42:05". */
    fun formatClock(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime().format(clock)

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

    /** Stable key for grouping, e.g. "2026-10". */
    fun yearMonthKey(epochDay: Long): String {
        val d = LocalDate.ofEpochDay(epochDay)
        return "%04d-%02d".format(d.year, d.monthValue)
    }

    /** e.g. "Октябрь 2026" */
    fun monthYearTitle(epochDay: Long): String {
        val d = LocalDate.ofEpochDay(epochDay)
        val month = when (d.month) {
            Month.JANUARY -> "Январь"
            Month.FEBRUARY -> "Февраль"
            Month.MARCH -> "Март"
            Month.APRIL -> "Апрель"
            Month.MAY -> "Май"
            Month.JUNE -> "Июнь"
            Month.JULY -> "Июль"
            Month.AUGUST -> "Август"
            Month.SEPTEMBER -> "Сентябрь"
            Month.OCTOBER -> "Октябрь"
            Month.NOVEMBER -> "Ноябрь"
            Month.DECEMBER -> "Декабрь"
        }
        return "$month ${d.year}"
    }

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    /**
     * Main workout block duration: cool-down first Play minus warm-up last Stop.
     * Returns null when either timestamp is missing or the interval is not positive.
     */
    fun formatMainBlockDuration(
        warmupEndedAtMillis: Long?,
        cooldownStartedAtMillis: Long?,
    ): String? {
        val start = warmupEndedAtMillis ?: return null
        val end = cooldownStartedAtMillis ?: return null
        val ms = end - start
        if (ms <= 0L) return null
        val totalMin = ms / 60_000L
        val hours = totalMin / 60L
        val minutes = totalMin % 60L
        return when {
            hours > 0L -> "$hours ч $minutes мин"
            else -> "$minutes мин"
        }
    }
}
