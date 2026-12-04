package dev.hayyan.waktusolat.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** The prayer the widget highlights, and whether it belongs to tomorrow. */
data class NextPrayer(
    val day: LocalDate,
    val prayer: Prayer,
    val time: LocalTime,
    val tomorrow: Boolean,
    /** false when the resolved day is not cached, so the caller shows `--:--` instead. */
    val timeKnown: Boolean,
)

object NextPrayerSelector {

    /**
     * First prayer strictly after [now]. After Isyak that is tomorrow's Subuh.
     * Returns null when today is not in the cache at all — the widget then highlights
     * nothing rather than guessing.
     */
    fun select(days: Map<LocalDate, PrayerDay>, now: LocalDateTime): NextPrayer? {
        val today = now.toLocalDate()
        val todayTimes = days[today] ?: return null
        val timeNow = now.toLocalTime()

        val next = Prayer.entries.firstOrNull { todayTimes.timeOf(it) > timeNow }
        if (next != null) {
            return NextPrayer(today, next, todayTimes.timeOf(next), tomorrow = false, timeKnown = true)
        }

        val tomorrow = today.plusDays(1)
        val tomorrowSubuh = days[tomorrow]?.subuh
        return NextPrayer(
            day = tomorrow,
            prayer = Prayer.SUBUH,
            time = tomorrowSubuh ?: LocalTime.MIDNIGHT,
            tomorrow = true,
            timeKnown = tomorrowSubuh != null,
        )
    }
}
