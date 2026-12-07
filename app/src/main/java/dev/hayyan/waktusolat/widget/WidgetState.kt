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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** One rendered line of the widget. */
data class PrayerRow(
    val label: String,
    val time: String,
    val highlighted: Boolean,
    val state: PrayerRowState = PrayerRowState.UNKNOWN,
)

enum class PrayerRowState { UNKNOWN, PAST, NEXT, UPCOMING }

/**
 * The current slice of the day, used to tint the widget background. It follows the
 * prayer boundaries rather than clock hours, so the colour changes exactly at each
 * prayer boundary.
 */
enum class PrayerPhase { NIGHT, MORNING, MIDDAY, AFTERNOON, DUSK }

data class WidgetSnapshot(
    val rows: List<PrayerRow>,
    /** e.g. `TRG01 · Terengganu` */
    val zoneLabel: String,
    /** e.g. `Jumaat, 4 Dis 2026` */
    val dateLabel: String,
    /** Full area list for the accessibility description. */
    val zoneName: String,
    /** Current time-of-day phase for the background tint. */
    val phase: PrayerPhase,
    /** Display choices from the settings screen. */
    val options: WidgetOptions = WidgetOptions(),
)

/**
 * Builds the five widget rows from cached data only — this never touches the network.
 * Rendering must stay instant, so a missing cache degrades to `--:--` instead of waiting.
 */
object WidgetRows {

    /** Today's times, else the most recent day we do have (silent fallback). */
    private fun baseDay(days: Map<LocalDate, PrayerDay>, today: LocalDate): PrayerDay? =
        days[today] ?: days.keys.filter { it < today }.maxOrNull()?.let { days[it] }

    fun build(
        days: Map<LocalDate, PrayerDay>,
        now: LocalDateTime,
        use12Hour: Boolean = false,
    ): List<PrayerRow> {
        val today = now.toLocalDate()
        val base = baseDay(days, today)
            ?: return Prayer.entries.map {
                PrayerRow(it.label, "--:--", highlighted = false)
            }

        val next = NextPrayerSelector.select(days, now)
        val hasToday = base.date == today
        val rows = Prayer.entries.map { prayer ->
            val state = when {
                !hasToday -> PrayerRowState.UNKNOWN
                next?.tomorrow == true -> if (prayer == Prayer.SUBUH) {
                    PrayerRowState.NEXT
                } else {
                    PrayerRowState.PAST
                }
                next?.prayer == prayer -> PrayerRowState.NEXT
                next != null && prayer.ordinal < next.prayer.ordinal -> PrayerRowState.PAST
                else -> PrayerRowState.UPCOMING
            }
            PrayerRow(
                // Friday's Zohor is the Jumaat prayer. Use the cached day's date so a
                // stale fallback does not borrow today's weekday label.
                label = if (prayer == Prayer.ZOHOR && base.date.dayOfWeek == DayOfWeek.FRIDAY) {
                    "Jumaat"
                } else {
                    prayer.label
                },
                time = base.timeOf(prayer).widgetTime(use12Hour),
                highlighted = next != null && !next.tomorrow && next.prayer == prayer,
                state = state,
            )
        }.toMutableList()

        // After Isyak the highlighted line is tomorrow's Subuh, marked "esok".
        if (next != null && next.tomorrow) {
            rows[0] = PrayerRow(
                label = "${Prayer.SUBUH.label} · esok",
                time = if (next.timeKnown) next.time.widgetTime(use12Hour) else "--:--",
                highlighted = true,
                state = PrayerRowState.NEXT,
            )
        }
        return rows
    }

    /**
     * Maps the current clock time onto the prayer windows. Before Subuh and after Isyak
     * both read as [PrayerPhase.NIGHT]; the tint warms through the day and turns rose
     * between Maghrib and Isyak.
     */
    fun phaseFor(days: Map<LocalDate, PrayerDay>, now: LocalDateTime): PrayerPhase {
        val day = baseDay(days, now.toLocalDate()) ?: return PrayerPhase.NIGHT
        val time = now.toLocalTime()
        return when {
            time < day.subuh -> PrayerPhase.NIGHT
            time < day.zohor -> PrayerPhase.MORNING
            time < day.asar -> PrayerPhase.MIDDAY
            time < day.maghrib -> PrayerPhase.AFTERNOON
            time < day.isyak -> PrayerPhase.DUSK
            else -> PrayerPhase.NIGHT
        }
    }

    /** 24-hour by default; the settings screen can switch the rows to Malay 12-hour. */
    private fun LocalTime.widgetTime(use12Hour: Boolean): String {
        if (!use12Hour) return hhmm()
        val hour = if (this.hour % 12 == 0) 12 else this.hour % 12
        val suffix = when {
            this.hour < 12 -> "PG"
            this.hour < 19 -> "PTG"
            else -> "MLM"
        }
        return "%d:%02d %s".format(hour, minute, suffix)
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
    ): Flow<WidgetSnapshot> = combine(
        PrayerStore(context).stateFlow,
        refreshTick,
        WidgetSettingsStore(context).optionsFlow,
    ) { state, _, options ->
        fromState(state, nowProvider(), options)
    }

    suspend fun load(
        context: Context,
        now: LocalDateTime = LocalDateTime.now(KUALA_LUMPUR),
    ): WidgetSnapshot = fromState(
        state = PrayerStore(context).stateFlow.first(),
        now = now,
        options = WidgetSettingsStore(context).optionsFlow.first(),
    )

    private fun fromState(
        state: StoredPrayerState,
        now: LocalDateTime,
        options: WidgetOptions,
    ): WidgetSnapshot {
        val days = state.cached?.days ?: state.previous?.days ?: emptyMap()
        val zone = state.cached?.zone ?: state.zone
        val info = Zones.byCode(zone)
        return WidgetSnapshot(
            rows = WidgetRows.build(days, now, options.use12Hour),
            zoneLabel = listOfNotNull(zone, info?.negeri).joinToString(" · "),
            dateLabel = MalayDate.format(now.toLocalDate()),
            zoneName = info?.daerah ?: zone,
            phase = WidgetRows.phaseFor(days, now),
            options = options,
        )
    }
}
