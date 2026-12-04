package dev.hayyan.waktusolat.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dev.hayyan.waktusolat.data.KUALA_LUMPUR
import dev.hayyan.waktusolat.data.PrayerStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.TimeUnit

object SyncScheduler {

    private const val PERIODIC_WORK = "waktusolat-sync-periodic"
    private const val IMMEDIATE_WORK = "waktusolat-sync-now"

    private val networkConstraint = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /** Daily check that re-fetches on Jan 1 (or after a long offline stretch). */
    fun ensurePeriodic(context: Context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SyncWorker>(1, TimeUnit.DAYS)
                .setConstraints(networkConstraint)
                // The first run is handled by the immediate one-shot below; delaying the
                // periodic job keeps both from fetching the same year at once.
                .setInitialDelay(6, TimeUnit.HOURS)
                .build(),
        )
    }

    /** Runs the daily check and the immediate work; safe to call from anywhere. */
    fun ensureScheduled(context: Context) {
        ensurePeriodic(context)
        syncIfStale(context)
    }

    fun syncNow(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(networkConstraint)
                .build(),
        )
    }

    /** Only enqueues work when the cache cannot answer "what time is Zohor today". */
    fun syncIfStale(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            val cached = PrayerStore(appContext).cachedYear()
            val today = LocalDate.now(KUALA_LUMPUR)
            if (cached?.days?.get(today) == null) syncNow(appContext)
        }
    }
}
