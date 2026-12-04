package dev.hayyan.waktusolat.widget

import android.content.Context
import dev.hayyan.waktusolat.data.KUALA_LUMPUR
import dev.hayyan.waktusolat.data.MalayDate
import dev.hayyan.waktusolat.data.NextPrayerSelector
import dev.hayyan.waktusolat.data.Prayer
import dev.hayyan.waktusolat.data.PrayerDay
import dev.hayyan.waktusolat.data.PrayerStore
import dev.hayyan.waktusolat.data.StoredPrayerState
import dev.hayyan.waktusolat.data.Zones
import dev.hayyan.waktusolat.data.hhmm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime

/** One rendered line of the widget. */
data class PrayerRow(
    val label: String,
    val time: String,
    val highlighted: Boolean,
)

data class WidgetSnapshot(
    val rows: List<PrayerRow>,
    /** e.g. `TRG01 · Terengganu` */
    val zoneLabel: String,
    /** e.g. `Jumaat, 4 Dis 2026` */
    val dateLabel: String,
    /** Full area list for the accessibility description. */
    val zoneName: String,
)

/**
 * Builds the five widget rows from cached data only — this never touches the network.
 * Rendering must stay instant, so a missing cache degrades to `--:--` instead of waiting.
 */
object WidgetRows {

    fun build(days: Map<LocalDate, PrayerDay>, now: LocalDateTime): List<PrayerRow> {
        val today = now.toLocalDate()
        // Today's times, else the most recent day we do have (silent fallback, no highlight).
        val base = days[today] ?: days.keys.filter { it < today }.maxOrNull()?.let { days[it] }
            ?: return Prayer.entries.map { PrayerRow(it.label, "--:--", highlighted = false) }

        val next = NextPrayerSelector.select(days, now)
        val rows = Prayer.entries.map { prayer ->
            PrayerRow(
                label = prayer.label,
                time = base.timeOf(prayer).hhmm(),
                highlighted = next != null && !next.tomorrow && next.prayer == prayer,
            )
        }.toMutableList()

        // After Isyak the highlighted line is tomorrow's Subuh, marked "esok".
        if (next != null && next.tomorrow) {
            rows[0] = PrayerRow(
                label = "${Prayer.SUBUH.label} · esok",
                time = if (next.timeKnown) next.time.hhmm() else "--:--",
                highlighted = true,
            )
        }
        return rows
    }
}

object WidgetSnapshots {

    private val refreshTick = MutableStateFlow(0L)

    /** Signals active widget observers to rebuild with the current clock time. */
    fun requestRefresh() {
        refreshTick.value++
    }

    fun observe(
        context: Context,
        nowProvider: () -> LocalDateTime = { LocalDateTime.now(KUALA_LUMPUR) },
    ): Flow<WidgetSnapshot> =
        combine(PrayerStore(context).stateFlow, refreshTick) { state, _ ->
            fromState(state, nowProvider())
        }

    suspend fun load(
        context: Context,
        now: LocalDateTime = LocalDateTime.now(KUALA_LUMPUR),
    ): WidgetSnapshot = fromState(PrayerStore(context).stateFlow.first(), now)

    private fun fromState(state: StoredPrayerState, now: LocalDateTime): WidgetSnapshot {
        val days = state.cached?.days ?: state.previous?.days ?: emptyMap()
        val zone = state.cached?.zone ?: state.zone
        val info = Zones.byCode(zone)
        return WidgetSnapshot(
            rows = WidgetRows.build(days, now),
            zoneLabel = listOfNotNull(zone, info?.negeri).joinToString(" · "),
            dateLabel = MalayDate.format(now.toLocalDate()),
            zoneName = info?.daerah ?: zone,
        )
    }
}
