package dev.hayyan.waktusolat

import dev.hayyan.waktusolat.data.NextPrayerSelector
import dev.hayyan.waktusolat.data.Prayer
import dev.hayyan.waktusolat.data.PrayerDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class NextPrayerTest {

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
    fun `before Subuh highlights Subuh today`() {
        val next = NextPrayerSelector.select(days, today.atTime(4, 0))!!
        assertEquals(Prayer.SUBUH, next.prayer)
        assertFalse(next.tomorrow)
        assertTrue(next.timeKnown)
        assertEquals(LocalTime.of(5, 49), next.time)
    }

    @Test
    fun `between Zohor and Asar highlights Asar`() {
        val next = NextPrayerSelector.select(days, today.atTime(15, 0))!!
        assertEquals(Prayer.ASAR, next.prayer)
        assertEquals(today, next.day)
    }

    @Test
    fun `exactly at a boundary moves to the next prayer`() {
        val next = NextPrayerSelector.select(days, today.atTime(12, 59))!!
        assertEquals(Prayer.ASAR, next.prayer)
    }

    @Test
    fun `after Isyak highlights tomorrow Subuh`() {
        val next = NextPrayerSelector.select(days, today.atTime(21, 0))!!
        assertEquals(Prayer.SUBUH, next.prayer)
        assertTrue(next.tomorrow)
        assertTrue(next.timeKnown)
        assertEquals(tomorrow, next.day)
    }

    @Test
    fun `after Isyak without tomorrow cached still marks esok but has no time`() {
        val only = mapOf(today to day(today))
        val next = NextPrayerSelector.select(only, today.atTime(23, 30))!!
        assertEquals(Prayer.SUBUH, next.prayer)
        assertTrue(next.tomorrow)
        assertFalse(next.timeKnown)
    }

    @Test
    fun `no cache for today means no highlight`() {
        assertNull(NextPrayerSelector.select(emptyMap(), today.atTime(9, 0)))
        assertNull(NextPrayerSelector.select(mapOf(tomorrow to day(tomorrow)), today.atTime(9, 0)))
    }

    @Test
    fun `empty day map is handled`() {
        assertNull(NextPrayerSelector.select(emptyMap(), LocalDateTime.of(2026, 12, 4, 9, 0)))
    }
}
