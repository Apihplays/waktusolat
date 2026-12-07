package dev.hayyan.waktusolat

import dev.hayyan.waktusolat.data.PrayerDay
import dev.hayyan.waktusolat.widget.PrayerPhase
import dev.hayyan.waktusolat.widget.PrayerRowState
import dev.hayyan.waktusolat.widget.WidgetRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class WidgetRowsTest {

    private val today = LocalDate.of(2026, 12, 4)
    private val tomorrow = today.plusDays(1)

    private fun day(date: LocalDate) = PrayerDay(
        date = date,
        subuh = LocalTime.of(5, 49),
        zohor = LocalTime.of(12, 59),
        asar = LocalTime.of(16, 21),
        maghrib = LocalTime.of(18, 54),
        isyak = LocalTime.of(20, 8),
    )

    private val days = mapOf(today to day(today), tomorrow to day(tomorrow))

    @Test
    fun `renders five rows in order with the next prayer highlighted`() {
        val rows = WidgetRows.build(days, today.atTime(15, 0))

        // 4 Dec 2026 is a Friday, so Zohor is labelled Jumaat.
        assertEquals(listOf("Subuh", "Jumaat", "Asar", "Maghrib", "Isyak"), rows.map { it.label })
        assertEquals(listOf("05:49", "12:59", "16:21", "18:54", "20:08"), rows.map { it.time })
        assertEquals(listOf(false, false, true, false, false), rows.map { it.highlighted })
        assertEquals(
            listOf(PrayerRowState.PAST, PrayerRowState.PAST, PrayerRowState.NEXT,
                PrayerRowState.UPCOMING, PrayerRowState.UPCOMING),
            rows.map { it.state },
        )
    }

    @Test
    fun `after Isyak highlights Subuh labelled esok with tomorrow's time`() {
        val rows = WidgetRows.build(days, today.atTime(22, 0))

        assertTrue(rows[0].highlighted)
        assertEquals("Subuh · esok", rows[0].label)
        assertEquals("05:49", rows[0].time)
        assertTrue(rows.drop(1).none { it.highlighted })
        assertEquals(PrayerRowState.NEXT, rows[0].state)
        assertTrue(rows.drop(1).all { it.state == PrayerRowState.PAST })
    }

    @Test
    fun `esok row falls back to dashes when tomorrow is not cached`() {
        val rows = WidgetRows.build(mapOf(today to day(today)), today.atTime(22, 0))

        assertEquals("Subuh · esok", rows[0].label)
        assertEquals("--:--", rows[0].time)
        assertTrue(rows[0].highlighted)
    }

    @Test
    fun `empty cache renders dashes and no highlight`() {
        val rows = WidgetRows.build(emptyMap(), today.atTime(9, 0))

        assertEquals(5, rows.size)
        assertTrue(rows.all { it.time == "--:--" })
        assertFalse(rows.any { it.highlighted })
        assertTrue(rows.all { it.state == PrayerRowState.UNKNOWN })
    }

    @Test
    fun `non-Friday keeps the Zohor label`() {
        val thursday = today.minusDays(1)
        val rows = WidgetRows.build(mapOf(thursday to day(thursday)), thursday.atTime(9, 0))

        assertEquals("Zohor", rows[1].label)
    }

    @Test
    fun `stale cache keeps the cached day's label`() {
        val thursday = today.minusDays(1)
        val rows = WidgetRows.build(mapOf(thursday to day(thursday)), today.atTime(9, 0))

        assertEquals("Zohor", rows[1].label)
    }

    @Test
    fun `stale cache shows the last known day without a highlight`() {
        val yesterday = today.minusDays(1)
        val rows = WidgetRows.build(mapOf(yesterday to day(yesterday)), today.atTime(9, 0))

        assertEquals("05:49", rows[0].time)
        assertFalse(rows.any { it.highlighted })
    }

    @Test
    fun `12-hour format uses Malay day parts for today and tomorrow`() {
        val todayRows = WidgetRows.build(days, today.atTime(15, 0), use12Hour = true)
        assertEquals(
            listOf("5:49 PG", "12:59 PTG", "4:21 PTG", "6:54 PTG", "8:08 MLM"),
            todayRows.map { it.time },
        )

        val nightRows = WidgetRows.build(days, today.atTime(22, 0), use12Hour = true)
        assertEquals("5:49 PG", nightRows[0].time)
    }

    @Test
    fun `phase follows today's prayer boundaries`() {
        fun phaseAt(hour: Int, minute: Int) =
            WidgetRows.phaseFor(days, today.atTime(hour, minute))

        assertEquals(PrayerPhase.NIGHT, phaseAt(5, 48))
        assertEquals(PrayerPhase.MORNING, phaseAt(5, 49))
        assertEquals(PrayerPhase.MORNING, phaseAt(12, 58))
        assertEquals(PrayerPhase.MIDDAY, phaseAt(12, 59))
        assertEquals(PrayerPhase.MIDDAY, phaseAt(16, 20))
        assertEquals(PrayerPhase.AFTERNOON, phaseAt(16, 21))
        assertEquals(PrayerPhase.AFTERNOON, phaseAt(18, 53))
        assertEquals(PrayerPhase.DUSK, phaseAt(18, 54))
        assertEquals(PrayerPhase.DUSK, phaseAt(20, 7))
        assertEquals(PrayerPhase.NIGHT, phaseAt(20, 8))
    }

    @Test
    fun `phase uses the latest cached day and falls back to night`() {
        val yesterday = today.minusDays(1)

        assertEquals(
            PrayerPhase.AFTERNOON,
            WidgetRows.phaseFor(mapOf(yesterday to day(yesterday)), today.atTime(17, 0)),
        )
        assertEquals(
            PrayerPhase.NIGHT,
            WidgetRows.phaseFor(emptyMap(), today.atTime(15, 0)),
        )
    }
}
