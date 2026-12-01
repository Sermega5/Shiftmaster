package com.shiftmaster.app.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Utilidades de fecha/hora compartidas por toda la aplicación. */
object TimeUtils {

    /** Locale fijo para que los nombres de días y meses siempre se muestren en español. */
    val SPANISH: Locale = Locale.forLanguageTag("es-ES")

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("d MMM", SPANISH)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", SPANISH)
    private val dayOfWeekFormatter = DateTimeFormatter.ofPattern("EEEE", SPANISH)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", SPANISH)

    /** Lunes de la semana a la que pertenece [date]. */
    fun startOfWeek(date: LocalDate): LocalDate = date.with(DayOfWeek.MONDAY)

    /** Los siete días de la semana que comienza en [weekStart]. */
    fun weekDates(weekStart: LocalDate): List<LocalDate> = (0L..6L).map { weekStart.plusDays(it) }

    /** Primer día del mes al que pertenece [date]. */
    fun startOfMonth(date: LocalDate): LocalDate = date.withDayOfMonth(1)

    /**
     * Días que forman la cuadrícula mensual de [anchor]: desde el lunes de la semana del día 1
     * hasta el domingo de la semana del último día del mes (semanas completas de lunes a domingo).
     */
    fun monthGrid(anchor: LocalDate): List<LocalDate> {
        val first = startOfMonth(anchor)
        val lastDay = first.withDayOfMonth(first.lengthOfMonth())
        val gridStart = startOfWeek(first)
        val gridEnd = startOfWeek(lastDay).plusDays(6)
        val days = ArrayList<LocalDate>(42)
        var current = gridStart
        while (!current.isAfter(gridEnd)) {
            days.add(current)
            current = current.plusDays(1)
        }
        return days
    }

    /** Formatea minutos desde medianoche como `HH:mm`. */
    fun formatMinuteOfDay(minute: Int): String {
        val normalized = ((minute % 1440) + 1440) % 1440
        return timeFormatter.format(
            LocalDateTime.of(2000, 1, 1, normalized / 60, normalized % 60),
        )
    }

    /** Formatea una duración en minutos como `8 h` o `8 h 30 min`. */
    fun formatDuration(totalMinutes: Int): String {
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours == 0 -> "$minutes min"
            minutes == 0 -> "$hours h"
            else -> "$hours h $minutes min"
        }
    }

    /** `1 dic` */
    fun formatDayMonth(date: LocalDate): String =
        capitalize(dayMonthFormatter.format(date))

    /** `Lunes, 1 de diciembre` */
    fun formatFullDate(date: LocalDate): String =
        capitalize(fullDateFormatter.format(date))

    /** `Lunes` */
    fun formatDayOfWeek(date: LocalDate): String =
        capitalize(dayOfWeekFormatter.format(date))

    /** `1 dic – 7 dic` */
    fun formatWeekRange(weekStart: LocalDate): String =
        "${formatDayMonth(weekStart)} – ${formatDayMonth(weekStart.plusDays(6))}"

    /** `Diciembre de 2026` */
    fun formatMonthYear(date: LocalDate): String =
        capitalize(monthYearFormatter.format(date))

    /** Letra del día de la semana (1 = lunes … 7 = domingo). */
    fun dayLetter(dayOfWeek: Int): String =
        when (dayOfWeek) {
            1 -> "L"
            2 -> "M"
            3 -> "X"
            4 -> "J"
            5 -> "V"
            6 -> "S"
            else -> "D"
        }

    /** Convierte un [LocalDateTime] a milisegundos desde la época usando la zona del dispositivo. */
    fun toEpochMillis(dateTime: LocalDateTime): Long =
        dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun capitalize(text: String): String =
        text.replaceFirstChar { char -> if (char.isLowerCase()) char.titlecase(SPANISH) else char.toString() }
}
