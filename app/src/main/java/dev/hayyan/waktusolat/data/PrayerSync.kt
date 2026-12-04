package dev.hayyan.waktusolat.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fetches and caches one zone's year. Shared by [dev.hayyan.waktusolat.work.SyncWorker] and
 * the zone picker, so an explicit zone switch can wait for real data instead of leaving the
 * widget on `--:--` until a worker happens to run.
 */
object PrayerSync {

    /** @return number of cached days on success; the network call runs on [Dispatchers.IO]. */
    suspend fun fetchAndCache(
        store: PrayerStore,
        zone: String,
        api: JakimApi = JakimApi(),
    ): Result<Int> = withContext(Dispatchers.IO) {
        api.fetchYear(zone).map { parsed ->
            store.write(
                PrayerYear(
                    zone = parsed.zone,
                    year = parsed.year,
                    fetchedAt = System.currentTimeMillis() / 1000,
                    days = parsed.days,
                ),
            )
            parsed.days.size
        }
    }
}
