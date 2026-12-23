package uz.focus.spike

import org.junit.Assert.assertEquals
import org.junit.Test

class RulesTest {
    @Test
    fun countsDownThenCountsOverrun() {
        assertEquals("30:00", pillText(0, 1800))
        assertEquals("00:01", pillText(1799, 1800))
        assertEquals("00:00", pillText(1800, 1800))
        assertEquals("+00:05", pillText(1805, 1800))
        assertEquals("+1:00:00", pillText(1800 + 3600, 1800))
    }
}
