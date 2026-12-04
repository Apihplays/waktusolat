package dev.hayyan.waktusolat

import dev.hayyan.waktusolat.data.PrayerCache
import dev.hayyan.waktusolat.data.PrayerDay
import dev.hayyan.waktusolat.data.PrayerYear
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PrayerCacheTest {

    private val date = LocalDate.of(2026, 12, 4)
    private val year = PrayerYear(
        zone = "TRG01",
        year = 2026,
        fetchedAt = 1_764_835_200L,
        days = mapOf(
            date to PrayerDay(
                date = date,
                subuh = LocalTime.of(5, 49),
                zohor = LocalTime.of(12, 59),
                asar = LocalTime.of(16, 21),
                maghrib = LocalTime.of(18, 54),
                isyak = LocalTime.of(20, 8),
            ),
        ),
    )

    @Test
    fun `round trips through JSON`() {
        val decoded = PrayerCache.decode(PrayerCache.encode(year))!!

        assertEquals(year.zone, decoded.zone)
        assertEquals(year.year, decoded.year)
        assertEquals(year.fetchedAt, decoded.fetchedAt)
        assertEquals(year.days, decoded.days)
    }

    @Test
    fun `encoded JSON stays compact and drops unused fields`() {
        val json = PrayerCache.encode(year)

        assertEquals(false, json.contains("imsak"))
        assertEquals(false, json.contains("syuruk"))
        assertEquals(false, json.contains("hijri"))
    }

    @Test
    fun `unknown schema version is rejected instead of trusted`() {
        assertNull(PrayerCache.decode("""{"v":99,"zone":"TRG01","year":2026,"days":{}}"""))
    }

    @Test
    fun `garbage is rejected`() {
        assertNull(PrayerCache.decode("not json"))
        assertNull(PrayerCache.decode("""{"v":1}"""))
        assertNull(PrayerCache.decode(null))
        assertNull(PrayerCache.decode("  "))
    }
}
