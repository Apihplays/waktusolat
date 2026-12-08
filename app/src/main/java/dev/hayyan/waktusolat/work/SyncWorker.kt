package dev.hayyan.waktusolat.work

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.hayyan.waktusolat.data.KUALA_LUMPUR
import dev.hayyan.waktusolat.data.PrayerStore
import dev.hayyan.waktusolat.data.PrayerSync
import dev.hayyan.waktusolat.data.SyncPolicy
import dev.hayyan.waktusolat.widget.PrayerWidget
import dev.hayyan.waktusolat.widget.WidgetAlarms
import java.time.LocalDateTime

/**
 * Fetches the current year's times when the cache is missing or belongs to another year.
 * That is at most one refresh per 30 days for a complete current-year cache; missing or stale
 * data triggers the next connected run.
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = PrayerStore(applicationContext)
        val zone = store.zone()
        val now = LocalDateTime.now(KUALA_LUMPUR)
        val currentYear = now.year
        val cached = store.cachedYear()
        if (!SyncPolicy.needsSync(cached, now)) {
            PrayerWidget.refreshAll(applicationContext)
            WidgetAlarms.scheduleNext(applicationContext)
            return Result.success()
        }

        val dayCount = PrayerSync.fetchAndCache(store, zone).getOrElse { error ->
            Log.w(TAG, "sync failed: ${error.message}")
            // Keep the existing cache untouched and retry with exponential backoff.
            return if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }

        PrayerWidget.refreshAll(applicationContext)
        WidgetAlarms.scheduleNext(applicationContext)
        Log.i(TAG, "cached $dayCount days for $zone $currentYear")
        return Result.success()
    }

    companion object {
        private const val TAG = "WaktuSolat"
        private const val MAX_ATTEMPTS = 4
    }
}
