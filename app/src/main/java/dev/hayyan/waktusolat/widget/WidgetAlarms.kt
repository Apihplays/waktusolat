package dev.hayyan.waktusolat.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dev.hayyan.waktusolat.data.KUALA_LUMPUR
import dev.hayyan.waktusolat.data.Prayer
import dev.hayyan.waktusolat.data.PrayerDay
import dev.hayyan.waktusolat.data.PrayerStore
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Inexact alarms that repaint the widget at midnight and just after each prayer boundary.
 * `setAndAllowWhileIdle` is deliberately inexact: a few minutes of drift only delays the
 * highlight slightly, and this way no `SCHEDULE_EXACT_ALARM` permission is needed.
 */
object WidgetAlarms {

    private const val REQUEST_CODE = 4711
    private const val ACTION_REPAINT = "dev.hayyan.waktusolat.action.REPAINT"

    /** Grace period after a boundary so the highlight never switches early. */
    private const val BOUNDARY_GRACE_SECONDS = 5L

    suspend fun scheduleNext(context: Context) {
        val days = PrayerStore(context).cachedYear()?.days.orEmpty()
        val now = LocalDateTime.now(KUALA_LUMPUR)
        val trigger = nextTrigger(days, now)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            trigger.atZone(KUALA_LUMPUR).toInstant().toEpochMilli(),
            pendingIntent(context),
        )
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(context))
    }

    /** Earliest of: midnight tomorrow, or the next prayer boundary today. */
    internal fun nextTrigger(days: Map<LocalDate, PrayerDay>, now: LocalDateTime): LocalDateTime {
        val midnight = now.toLocalDate().plusDays(1).atTime(0, 0, 30)
        val today = days[now.toLocalDate()]
        val nextBoundary = today?.let { day ->
            Prayer.entries
                .map { LocalDateTime.of(day.date, day.timeOf(it)).plusSeconds(BOUNDARY_GRACE_SECONDS) }
                .filter { it.isAfter(now) }
                .minOrNull()
        }
        return listOfNotNull(nextBoundary, midnight).min()
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WidgetUpdateReceiver::class.java).setAction(ACTION_REPAINT)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
