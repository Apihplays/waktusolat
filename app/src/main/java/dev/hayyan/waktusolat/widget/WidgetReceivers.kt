package dev.hayyan.waktusolat.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import dev.hayyan.waktusolat.data.KUALA_LUMPUR
import dev.hayyan.waktusolat.data.PrayerStore
import dev.hayyan.waktusolat.work.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Repaints on alarms, reboot, clock/timezone changes and app updates, then re-arms the
 * next alarm. If today's times are not cached it also kicks off a sync — but the repaint
 * itself never waits for the network.
 */
class WidgetUpdateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val cached = PrayerStore(appContext).cachedYear()
                if (cached?.days?.get(LocalDate.now(KUALA_LUMPUR)) == null) {
                    SyncScheduler.syncNow(appContext)
                }
                PrayerWidget.refreshAll(appContext)
                WidgetAlarms.scheduleNext(appContext)
            } finally {
                pending.finish()
            }
        }
    }
}

/**
 * Scope for work that outlives a receiver callback. Deliberately not `goAsync()`:
 * [GlanceAppWidgetReceiver.onUpdate] is not always called inside `onReceive`, and
 * `goAsync()` returns null there (it used to crash the process with an NPE).
 */
private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

/** Widget added/removed and launcher-driven updates. */
class PrayerWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = PrayerWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        val appContext = context.applicationContext
        receiverScope.launch {
            SyncScheduler.ensureScheduled(appContext)
            WidgetAlarms.scheduleNext(appContext)
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetAlarms.cancel(context)
    }
}
