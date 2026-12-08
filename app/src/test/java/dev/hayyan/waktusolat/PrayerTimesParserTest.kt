package dev.hayyan.waktusolat

import dev.hayyan.waktusolat.data.PrayerTimesParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PrayerTimesParserTest {

    private val fixture: String = checkNotNull(
        javaClass.classLoader?.getResource("jakim_year_TRG01.json"),
    ).readText()

    @Test
    fun `parses every complete day and drops the incomplete one`() {
        val parsed = PrayerTimesParser.parse(fixture, "TRG01").getOrThrow()

        assertEquals("TRG01", parsed.zone)
        assertEquals(2026, parsed.year)
        assertEquals(4, parsed.days.size)

        val fourth = parsed.days.getValue(LocalDate.of(2026, 12, 4))
        assertEquals(LocalTime.of(5, 49), fourth.subuh)
        assertEquals(LocalTime.of(12, 59), fourth.zohor)
        assertEquals(LocalTime.of(16, 21), fourth.asar)
        assertEquals(LocalTime.of(18, 54), fourth.maghrib)
        assertEquals(LocalTime.of(20, 8), fourth.isyak)

        // 06-Dis has no `asr` — the whole day is dropped rather than guessed.
        assertNull(parsed.days[LocalDate.of(2026, 12, 6)])
    }

    @Test
    fun `accepts both Malay and English month abbreviations`() {
        assertEquals(LocalDate.of(2026, 12, 4), PrayerTimesParser.parseDate("04-Dis-2026"))
        assertEquals(LocalDate.of(2026, 12, 7), PrayerTimesParser.parseDate("07-Dec-2026"))
        assertEquals(LocalDate.of(2026, 8, 17), PrayerTimesParser.parseDate("17-Ogos-2026"))
        assertEquals(LocalDate.of(2026, 3, 2), PrayerTimesParser.parseDate("02-Mac-2026"))
    }

    @Test
    fun `parses times with and without seconds`() {
        assertEquals(LocalTime.of(5, 49, 0), PrayerTimesParser.parseTime("05:49:00"))
        assertEquals(LocalTime.of(20, 8, 30), PrayerTimesParser.parseTime("20:08:30"))
    }

    @Test
    fun `rejects a response that is not OK`() {
        val body = fixture.replace("\"status\": \"OK!\"", "\"status\": \"ERROR\"")
        assertTrue(PrayerTimesParser.parse(body, "TRG01").isFailure)
    }

    @Test
    fun `rejects a response for another zone`() {
        assertTrue(PrayerTimesParser.parse(fixture, "TRG02").isFailure)
    }

    @Test
    fun `rejects a response without zone identity`() {
        val body = fixture.replace("\"zone\": \"TRG01\"", "\"zone\": \"\"")

        assertTrue(PrayerTimesParser.parse(body, "TRG01").isFailure)
    }

    @Test
    fun `rejects malformed seconds instead of converting them to zero`() {
        val body = fixture
            .replace("\"asr\": \"16:21:00\"", "\"asr\": \"16:21:bad\"")
            .replace("\"asr\": \"16:42:00\"", "\"asr\": \"16:42:bad\"")

        assertTrue(PrayerTimesParser.parse(body, "TRG01").isFailure)
    }

    @Test
    fun `rejects an HTML error page`() {
        assertTrue(PrayerTimesParser.parse("<html><body>Error 500</body></html>", "TRG01").isFailure)
    }

    @Test
    fun `rejects a response with no usable days`() {
        val body = """{"prayerTime":[],"status":"OK!","zone":"TRG01"}"""
        assertTrue(PrayerTimesParser.parse(body, "TRG01").isFailure)
    }
}
