package dev.hayyan.waktusolat

import dev.hayyan.waktusolat.data.Zones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZonesTest {

    @Test
    fun `vendored list holds all 60 JAKIM zones with unique codes`() {
        assertEquals(60, Zones.all.size)
        assertEquals(60, Zones.all.map { it.code }.distinct().size)
    }

    @Test
    fun `every code looks like a JAKIM zone code`() {
        val pattern = Regex("[A-Z]{3}\\d{2}")
        assertTrue(Zones.all.all { pattern.matches(it.code) })
    }

    @Test
    fun `default zone is TRG01 and covers Kuala Terengganu`() {
        assertEquals("TRG01", Zones.DEFAULT)
        val zone = requireNotNull(Zones.byCode("TRG01"))
        assertEquals("Terengganu", zone.negeri)
        assertTrue(zone.daerah.contains("Kuala Terengganu"))
        assertTrue(zone.daerah.contains("Kuala Nerus"))
    }

    @Test
    fun `Terengganu is listed first and has four zones`() {
        val grouped = Zones.grouped()
        assertEquals("Terengganu", grouped.first().first)
        assertEquals(4, grouped.first().second.size)
        assertEquals(Zones.negeriOrder.drop(1).sorted(), Zones.negeriOrder.drop(1))
    }
}
