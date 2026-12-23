package uz.focus.spike

import org.junit.Assert.assertEquals
import org.junit.Test

class RulesTest {
    @Test
    fun clockNeverGoesNegative() {
        assertEquals("30:00", clock(1800))
        assertEquals("1:00:05", clock(3605))
        assertEquals("00:00", clock(-5))
    }

    @Test
    fun extraMovesTheLimitByFiveMinutes() {
        assertEquals(1L, leftSec(1799_000, 30, false))
        assertEquals(0L, leftSec(1800_000, 30, false))
        assertEquals(300L, leftSec(1800_000, 30, true))
        assertEquals(0L, leftSec(2100_000, 30, true))
    }

    @Test
    fun durationShowsHoursOnlyWhenNeeded() {
        assertEquals("59 daqiqa", duration(59 * 60_000L + 59_000))
        assertEquals("2 soat 5 daqiqa", duration(125 * 60_000L))
    }
}
