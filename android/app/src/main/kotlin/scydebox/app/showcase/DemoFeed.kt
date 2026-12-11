package scydebox.app.showcase

import androidx.compose.runtime.Immutable
import kotlin.math.PI
import kotlin.math.sin
import java.util.Locale
import kotlin.random.Random

/** Built-in demo data for the Showcase screen (Phase 0: no PC connection yet). */
@Immutable
data class ShowcaseFrame(
    val tick: Long,
    val clock: String,
    val date: String,
    val cpuLoad: Float,
    val cpuTemp: Float,
    val gpuLoad: Float,
    val gpuTemp: Float,
    val ramUsedGb: Float,
    val ramTotalGb: Float,
    val netDown: FloatArray,
    val netUp: FloatArray,
    val downMbps: Float,
    val upMbps: Float,
    val pingGatewayMs: Int,
    val pingPublicMs: Int,
    val trackPositionS: Int,
    val trackDurationS: Int,
    val micOn: Boolean,
    val recording: Boolean,
) {
    override fun equals(other: Any?) = other is ShowcaseFrame && other.tick == tick
    override fun hashCode() = tick.hashCode()
}

/**
 * Deterministic generator: same seed + tick count → same frame, so screenshots are stable.
 * Ticks twice a second (KICKOFF Phase 0: demo data changes 2× per second).
 */
class DemoFeed(seed: Int = 7) {
    private val random = Random(seed)
    private val down = FloatArray(HISTORY)
    private val up = FloatArray(HISTORY)
    private var tick = 0L
    private var cpu = 34f
    private var gpu = 61f

    init {
        repeat(HISTORY) { advance() }
    }

    fun next(): ShowcaseFrame {
        advance()
        val t = tick.toDouble()
        val secondsOfDay = (21 * 3600 + 47 * 60 + tick / 2) % 86_400
        val h = secondsOfDay / 3600
        val m = (secondsOfDay / 60) % 60
        return ShowcaseFrame(
            tick = tick,
            clock = String.format(Locale.US, "%02d:%02d", h, m),
            date = "Thursday, 11 Dec",
            cpuLoad = cpu,
            cpuTemp = 44f + cpu * 0.35f,
            gpuLoad = gpu,
            gpuTemp = 50f + gpu * 0.3f,
            ramUsedGb = 18.4f + (sin(t / 40) * 1.2).toFloat(),
            ramTotalGb = 32f,
            netDown = down.copyOf(),
            netUp = up.copyOf(),
            downMbps = down.last(),
            upMbps = up.last(),
            pingGatewayMs = 2 + random.nextInt(2),
            pingPublicMs = 9 + random.nextInt(4),
            trackPositionS = (83 + tick / 2).toInt() % 214,
            trackDurationS = 214,
            micOn = (tick / 20) % 2 == 0L,
            recording = true,
        )
    }

    private fun advance() {
        tick++
        val t = tick.toDouble()
        cpu = (cpu + random.nextFloat() * 10f - 5f + (34f - cpu) * 0.1f).coerceIn(3f, 98f)
        gpu = (gpu + random.nextFloat() * 8f - 4f + (61f - gpu) * 0.08f).coerceIn(5f, 99f)
        System.arraycopy(down, 1, down, 0, HISTORY - 1)
        System.arraycopy(up, 1, up, 0, HISTORY - 1)
        down[HISTORY - 1] = (42 + 18 * sin(t * 2 * PI / 37) + random.nextFloat() * 12).toFloat().coerceAtLeast(0f)
        up[HISTORY - 1] = (3 + 1.5 * sin(t * 2 * PI / 23) + random.nextFloat()).toFloat().coerceAtLeast(0f)
    }

    companion object {
        const val HISTORY = 120
        const val TICK_MS = 500L
    }
}
