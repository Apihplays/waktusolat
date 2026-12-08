package dev.hayyan.waktusolat.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Malaysia has a fixed offset and no DST, but every time is still resolved through
 * this zone rather than the device's, so a phone set to another timezone still shows
 * Kuala Terengganu's prayer times.
 */
val KUALA_LUMPUR: ZoneId = ZoneId.of("Asia/Kuala_Lumpur")

/** The five prayers shown on the widget, in order. Labels are Malay-only by design. */
enum class Prayer(val label: String) {
    SUBUH("Subuh"),
    ZOHOR("Zohor"),
    ASAR("Asar"),
    MAGHRIB("Maghrib"),
    ISYAK("Isyak"),
}

/** One day's five prayer times, already reduced from JAKIM's raw row. */
data class PrayerDay(
    val date: LocalDate,
    val subuh: LocalTime,
    val zohor: LocalTime,
    val asar: LocalTime,
    val maghrib: LocalTime,
    val isyak: LocalTime,
) {
    fun timeOf(prayer: Prayer): LocalTime = when (prayer) {
        Prayer.SUBUH -> subuh
        Prayer.ZOHOR -> zohor
        Prayer.ASAR -> asar
        Prayer.MAGHRIB -> maghrib
        Prayer.ISYAK -> isyak
    }
}

/**
 * A whole calendar year of times for one zone.
 *
 * JAKIM's `period=month` only ever returns the current month and its `period=duration`
 * route is broken server-side (HTTP 400/500 for every date format), so there is no way to
 * prefetch next month. `period=year` returns all 365 days in one response instead, which
 * means one request per year and no month-rollover gap. The sync worker still revalidates
 * complete current-year data periodically so source corrections can arrive without an app update.
 */
data class PrayerYear(
    val zone: String,
    val year: Int,
    val fetchedAt: Long,
    val days: Map<LocalDate, PrayerDay>,
)
