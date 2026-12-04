package dev.hayyan.waktusolat.data

import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

/**
 * JSON codec for the cached year.
 *
 * Shape (kept short — imsak/syuruk/dhuha/hijri/bearing are dropped before writing):
 * ```
 * {"v":1,"zone":"TRG01","year":2026,"fetchedAt":1764835200,
 *  "days":{"2026-12-04":{"subuh":"05:49","zohor":"12:59","asar":"16:21","maghrib":"18:54","isyak":"20:08"}}}
 * ```
 * An unknown `v` makes the whole blob unusable rather than risky: the caller refetches.
 */
object PrayerCache {

    private const val VERSION = 1

    fun encode(year: PrayerYear): String {
        val days = JSONObject()
        for ((date, day) in year.days) {
            days.put(
                date.toString(),
                JSONObject()
                    .put("subuh", day.subuh.hhmm())
                    .put("zohor", day.zohor.hhmm())
                    .put("asar", day.asar.hhmm())
                    .put("maghrib", day.maghrib.hhmm())
                    .put("isyak", day.isyak.hhmm()),
            )
        }
        return JSONObject()
            .put("v", VERSION)
            .put("zone", year.zone)
            .put("year", year.year)
            .put("fetchedAt", year.fetchedAt)
            .put("days", days)
            .toString()
    }

    /** @return null for missing, corrupt, or future-schema data — never throws. */
    fun decode(raw: String?): PrayerYear? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(raw)
            if (root.optInt("v", -1) != VERSION) return null
            val daysObj = root.optJSONObject("days") ?: return null
            val days = LinkedHashMap<LocalDate, PrayerDay>()
            for (key in daysObj.keys()) {
                val row = daysObj.optJSONObject(key) ?: continue
                val date = LocalDate.parse(key)
                days[date] = PrayerDay(
                    date = date,
                    subuh = row.time("subuh"),
                    zohor = row.time("zohor"),
                    asar = row.time("asar"),
                    maghrib = row.time("maghrib"),
                    isyak = row.time("isyak"),
                )
            }
            if (days.isEmpty()) return null
            PrayerYear(
                zone = root.getString("zone"),
                year = root.getInt("year"),
                fetchedAt = root.optLong("fetchedAt", 0L),
                days = days.toSortedMap(),
            )
        }.getOrNull()
    }

    private fun JSONObject.time(key: String): LocalTime = LocalTime.parse(getString(key))
}

/** `05:49` — the widget never shows seconds. */
fun LocalTime.hhmm(): String = "%02d:%02d".format(hour, minute)
