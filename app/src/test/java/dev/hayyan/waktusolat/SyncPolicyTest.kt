package dev.hayyan.waktusolat

import dev.hayyan.waktusolat.data.KUALA_LUMPUR
import dev.hayyan.waktusolat.data.PrayerDay
import dev.hayyan.waktusolat.data.PrayerYear
import dev.hayyan.waktusolat.data.SyncPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class SyncPolicyTest {

    private val now = LocalDateTime.of(2026, 12, 8, 9, 0)
    private val today = now.toLocalDate()
    private val day = PrayerDay(
        date = today,
        subuh = LocalTime.of(5, 49),
        zohor = LocalTime.of(12, 59),
        asar = LocalTime.of(16, 21),
        maghrib = LocalTime.of(18, 54),
        isyak = LocalTime.of(20, 8),
    )

    private fun cache(fetchedAt: Long, days: Map<LocalDate, PrayerDay> = mapOf(today to day)) =
        PrayerYear("TRG01", 2026, fetchedAt, days)

    @Test
    fun `syncs when cache is missing`() {
        assertTrue(SyncPolicy.needsSync(null, now))
    }

    @Test
    fun `syncs when today's row is missing`() {
        val fetchedAt = now.atZone(KUALA_LUMPUR).toEpochSecond()

        assertTrue(SyncPolicy.needsSync(cache(fetchedAt, emptyMap()), now))
    }

    @Test
    fun `does not sync fresh complete current-year cache`() {
        val fetchedAt = now.atZone(KUALA_LUMPUR).toEpochSecond() - 60

        assertFalse(SyncPolicy.needsSync(cache(fetchedAt), now))
    }

    @Test
    fun `syncs stale complete current-year cache`() {
        val fetchedAt = now.atZone(KUALA_LUMPUR).toEpochSecond() - SyncPolicy.MAX_CACHE_AGE_SECONDS

        assertTrue(SyncPolicy.needsSync(cache(fetchedAt), now))
    }
}