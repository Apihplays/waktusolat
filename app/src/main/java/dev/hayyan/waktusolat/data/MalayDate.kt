package dev.hayyan.waktusolat.data

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Malay date text for the widget header, e.g. `Jumaat, 4 Dis 2026`.
 *
 * Spelled out by hand instead of via `DateTimeFormatter` + `Locale("ms")`: the Android
 * locale data for Malay varies by ROM, and a wrong month name on the widget would be
 * worse than a few lines of table.
 */
object MalayDate {

    private val DAYS = mapOf(
        DayOfWeek.MONDAY to "Isnin",
        DayOfWeek.TUESDAY to "Selasa",
        DayOfWeek.WEDNESDAY to "Rabu",
        DayOfWeek.THURSDAY to "Khamis",
        DayOfWeek.FRIDAY to "Jumaat",
        DayOfWeek.SATURDAY to "Sabtu",
        DayOfWeek.SUNDAY to "Ahad",
    )

    private val MONTHS = listOf(
        "Jan", "Feb", "Mac", "Apr", "Mei", "Jun",
        "Jul", "Ogos", "Sep", "Okt", "Nov", "Dis",
    )

    fun format(date: LocalDate): String {
        val day = DAYS.getValue(date.dayOfWeek)
        val month = MONTHS[date.monthValue - 1]
        return "$day, ${date.dayOfMonth} $month ${date.year}"
    }

    fun formatCompact(date: LocalDate): String =
        "${date.dayOfMonth} ${MONTHS[date.monthValue - 1]}"
}
