package scydebox.core.diagnostics

/** Per-screen frame counters. Pure Kotlin so it is unit-testable; fed from JankStats on the main thread. */
class JankAggregator {
    data class ScreenStats(
        val screen: String,
        val frames: Long,
        val janky: Long,
        /** Worst frame duration seen, in ms. */
        val worstMs: Double,
    ) {
        val jankPercent: Double get() = if (frames == 0L) 0.0 else janky * 100.0 / frames
    }

    private class Counter(var frames: Long = 0, var janky: Long = 0, var worstNs: Long = 0)

    private val counters = LinkedHashMap<String, Counter>()

    @Synchronized
    fun record(screen: String, durationNs: Long, isJank: Boolean) {
        val c = counters.getOrPut(screen) { Counter() }
        c.frames++
        if (isJank) c.janky++
        if (durationNs > c.worstNs) c.worstNs = durationNs
    }

    @Synchronized
    fun snapshot(): List<ScreenStats> = counters.map { (k, c) ->
        ScreenStats(k, c.frames, c.janky, c.worstNs / 1_000_000.0)
    }

    @Synchronized
    fun reset() = counters.clear()

    companion object {
        /** Screen name used before any screen registers itself. */
        const val UNKNOWN = "unknown"
    }
}
