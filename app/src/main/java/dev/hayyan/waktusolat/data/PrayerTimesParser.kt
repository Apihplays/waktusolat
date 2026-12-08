package dev.hayyan.waktusolat.data

import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

/** Result of a successful parse: the year's days plus the zone they belong to. */
data class ParsedTimes(
    val zone: String,
    val year: Int,
    val days: Map<LocalDate, PrayerDay>,
)

/**
 * Turns JAKIM's `takwimsolat` JSON into [PrayerDay] values.
 *
 * The endpoint is unofficial and its date strings use **Malay** month abbreviations
 * (`01-Dis-2026`, `Ogos`), not the English ones the JVM would produce for `MMM`. Both
 * spellings are accepted so the parser keeps working if JAKIM ever switches back.
 */
object PrayerTimesParser {

    private val MONTHS: Map<String, Int> = mapOf(
        "jan" to 1,
        "feb" to 2,
        "mac" to 3, "mar" to 3,
        "apr" to 4,
        "mei" to 5, "may" to 5,
        "jun" to 6,
        "jul" to 7,
        "ogo" to 8, "ogos" to 8, "aug" to 8,
        "sep" to 9,
        "okt" to 10, "oct" to 10,
        "nov" to 11,
        "dis" to 12, "dec" to 12,
    )

    /**
     * @param requestedZone the zone the request was made for; a response for a different
     *   zone is rejected rather than cached under the wrong name.
     */
    fun parse(body: String, requestedZone: String): Result<ParsedTimes> = runCatching {
        val trimmed = body.trim()
        require(trimmed.startsWith("{")) { "response is not JSON (captive portal or HTML error page)" }

        val root = JSONObject(trimmed)
        val status = root.optString("status")
        require(status.equals("OK!", ignoreCase = true)) { "unexpected status: $status" }

        val zone = root.optString("zone").trim()
        require(zone.isNotEmpty()) { "missing response zone" }
        require(zone.equals(requestedZone, ignoreCase = true)) {
            "response zone $zone does not match requested $requestedZone"
        }

        val rows = root.optJSONArray("prayerTime") ?: error("missing prayerTime array")
        val days = LinkedHashMap<LocalDate, PrayerDay>()
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val day = runCatching { row.toPrayerDay() }.getOrNull()
            // A row with a missing or unparsable time is dropped, never guessed.
            if (day != null) days[day.date] = day
        }
        require(days.isNotEmpty()) { "no valid prayer days in response" }

        val year = days.keys.maxOf { it.year }
        ParsedTimes(zone = zone, year = year, days = days.toSortedMap())
    }

    private fun JSONObject.toPrayerDay(): PrayerDay {
        val date = parseDate(getString("date"))
        return PrayerDay(
            date = date,
            subuh = parseTime(getString("fajr")),
            zohor = parseTime(getString("dhuhr")),
            asar = parseTime(getString("asr")),
            maghrib = parseTime(getString("maghrib")),
            isyak = parseTime(getString("isha")),
        )
    }

    internal fun parseDate(raw: String): LocalDate {
        val parts = raw.trim().split('-')
        require(parts.size == 3) { "bad date: $raw" }
        val day = parts[0].toIntOrNull() ?: error("bad day in $raw")
        val month = MONTHS[parts[1].trim().lowercase()] ?: error("bad month in $raw")
        val year = parts[2].toIntOrNull() ?: error("bad year in $raw")
        return LocalDate.of(year, month, day)
    }

    internal fun parseTime(raw: String): LocalTime {
        val parts = raw.trim().split(':')
        require(parts.size in 2..3) { "bad time: $raw" }
        val hour = parts[0].toIntOrNull() ?: error("bad hour in $raw")
        val minute = parts[1].toIntOrNull() ?: error("bad minute in $raw")
        val second = if (parts.size == 3) {
            parts[2].toIntOrNull() ?: error("bad second in $raw")
        } else {
            0
        }
        return LocalTime.of(hour, minute, second)
    }
}
