package scydebox.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import scydebox.app.showcase.DemoFeed

class DemoFeedTest {
    @Test
    fun deterministicForSeed() {
        assertEquals(DemoFeed(1).next().cpuLoad, DemoFeed(1).next().cpuLoad, 0f)
    }

    @Test
    fun valuesStayInRangeAndChange() {
        val feed = DemoFeed()
        val first = feed.next()
        repeat(500) {
            val f = feed.next()
            assertTrue(f.cpuLoad in 0f..100f && f.gpuLoad in 0f..100f)
            assertEquals(DemoFeed.HISTORY, f.netDown.size)
            assertTrue(f.netDown.all { it >= 0f })
        }
        assertNotEquals(first.tick, feed.next().tick)
    }
}
