package dev.hayyan.waktusolat

import dev.hayyan.waktusolat.data.MalayDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class MalayDateTest {

    @Test
    fun `formats day name, date and Malay month`() {
        assertEquals("Jumaat, 4 Dis 2026", MalayDate.format(LocalDate.of(2026, 12, 4)))
    }

    @Test
    fun `uses Malay names for every month and weekday`() {
        assertEquals("Ahad, 1 Mac 2026", MalayDate.format(LocalDate.of(2026, 3, 1)))
        assertEquals("Isnin, 17 Ogos 2026", MalayDate.format(LocalDate.of(2026, 8, 17)))
        assertEquals("Khamis, 1 Jan 2026", MalayDate.format(LocalDate.of(2026, 1, 1)))
    }

    @Test
    fun `formats compact date for narrow widget headers`() {
        assertEquals("4 Dis", MalayDate.formatCompact(LocalDate.of(2026, 12, 4)))
    }
}
