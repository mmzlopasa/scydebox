package scydebox.core.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Test

class JankAggregatorTest {
    @Test
    fun countsFramesAndJankPerScreen() {
        val a = JankAggregator()
        repeat(95) { a.record("showcase", 16_000_000, isJank = false) }
        repeat(5) { a.record("showcase", 40_000_000, isJank = true) }
        a.record("diagnostics", 8_000_000, isJank = false)

        val s = a.snapshot().associateBy { it.screen }
        assertEquals(100, s.getValue("showcase").frames)
        assertEquals(5.0, s.getValue("showcase").jankPercent, 0.0001)
        assertEquals(40.0, s.getValue("showcase").worstMs, 0.0001)
        assertEquals(0.0, s.getValue("diagnostics").jankPercent, 0.0001)
    }

    @Test
    fun resetClears() {
        val a = JankAggregator()
        a.record("x", 1, true)
        a.reset()
        assertEquals(emptyList<JankAggregator.ScreenStats>(), a.snapshot())
    }
}
