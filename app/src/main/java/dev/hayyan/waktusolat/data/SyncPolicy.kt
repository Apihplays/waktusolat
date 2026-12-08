package dev.hayyan.waktusolat.data

import java.time.LocalDateTime

object SyncPolicy {

    const val MAX_CACHE_AGE_SECONDS = 30L * 24L * 60L * 60L

    fun needsSync(cached: PrayerYear?, now: LocalDateTime): Boolean {
        val today = now.toLocalDate()
        if (cached == null || cached.year != today.year || cached.days[today] == null) return true

        val fetchedAt = now.atZone(KUALA_LUMPUR).toEpochSecond() - cached.fetchedAt
        return fetchedAt >= MAX_CACHE_AGE_SECONDS
    }
}