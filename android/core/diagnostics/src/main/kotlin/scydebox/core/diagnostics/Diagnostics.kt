package scydebox.core.diagnostics

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Debug
import android.os.Process
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import androidx.metrics.performance.JankStats
import androidx.metrics.performance.PerformanceMetricsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** Key of the JankStats state that names the visible screen (CLAUDE.md rule 21). */
const val SCREEN_STATE_KEY = "screen"

data class DeviceInfo(
    val model: String,
    val androidRelease: String,
    val sdkInt: Int,
    val widthPx: Int,
    val heightPx: Int,
    val density: Float,
    val widthDp: Int,
    val heightDp: Int,
    val refreshRateHz: Float,
)

data class MemoryInfo(
    val pssKb: Long,
    val javaHeapUsedKb: Long,
    val javaHeapMaxKb: Long,
    val lowRamDevice: Boolean,
)

data class DiagnosticsSnapshot(
    val appVersion: String,
    val appVersionCode: Long,
    val device: DeviceInfo,
    val memory: MemoryInfo?,
    val coldStartMs: Long?,
    val screens: List<JankAggregator.ScreenStats>,
    val trackingSeconds: Long,
)

/**
 * Collects frame and memory metrics for the Diagnostics screen (PLAN.md §3.6).
 * Phase 0 shows them only; Phase 1 adds the sanitised "Report" issue.
 */
class Diagnostics(private val appVersion: String, private val appVersionCode: Long) {
    val aggregator = JankAggregator()

    private var jankStats: JankStats? = null
    private var trackingSince = SystemClock.elapsedRealtime()

    private val _coldStartMs = MutableStateFlow<Long?>(null)
    val coldStartMs: StateFlow<Long?> = _coldStartMs.asStateFlow()

    /** Call from Activity.onCreate after setContent. */
    fun attach(activity: Activity) {
        val window = activity.window
        jankStats = JankStats.createAndTrack(window) { frame ->
            val screen = frame.states.firstOrNull { it.key == SCREEN_STATE_KEY }?.value ?: JankAggregator.UNKNOWN
            aggregator.record(screen, frame.frameDurationUiNanos, frame.isJank)
        }
        if (_coldStartMs.value == null) measureColdStart(window.decorView)
    }

    fun setTracking(enabled: Boolean) {
        jankStats?.isTrackingEnabled = enabled
    }

    fun reset() {
        aggregator.reset()
        trackingSince = SystemClock.elapsedRealtime()
    }

    private fun measureColdStart(decor: View) {
        val listener = object : ViewTreeObserver.OnDrawListener {
            var done = false
            override fun onDraw() {
                if (done) return
                done = true
                _coldStartMs.value = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
                decor.post { decor.viewTreeObserver.removeOnDrawListener(this) }
            }
        }
        decor.viewTreeObserver.addOnDrawListener(listener)
    }

    /** Reads memory off the main thread (Debug.getMemoryInfo can take tens of ms). */
    suspend fun snapshot(context: Context, view: View): DiagnosticsSnapshot {
        val device = deviceInfo(context, view)
        val memory = withContext(Dispatchers.Default) { memoryInfo(context) }
        return DiagnosticsSnapshot(
            appVersion = appVersion,
            appVersionCode = appVersionCode,
            device = device,
            memory = memory,
            coldStartMs = _coldStartMs.value,
            screens = aggregator.snapshot(),
            trackingSeconds = (SystemClock.elapsedRealtime() - trackingSince) / 1000,
        )
    }

    private fun deviceInfo(context: Context, view: View): DeviceInfo {
        val dm = context.resources.displayMetrics
        return DeviceInfo(
            model = Build.MODEL,
            androidRelease = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            widthPx = dm.widthPixels,
            heightPx = dm.heightPixels,
            density = dm.density,
            widthDp = (dm.widthPixels / dm.density).toInt(),
            heightDp = (dm.heightPixels / dm.density).toInt(),
            refreshRateHz = view.display?.refreshRate ?: 0f,
        )
    }

    private fun memoryInfo(context: Context): MemoryInfo {
        val mi = Debug.MemoryInfo()
        Debug.getMemoryInfo(mi)
        val rt = Runtime.getRuntime()
        val am = context.getSystemService(ActivityManager::class.java)
        return MemoryInfo(
            pssKb = mi.totalPss.toLong(),
            javaHeapUsedKb = (rt.totalMemory() - rt.freeMemory()) / 1024,
            javaHeapMaxKb = rt.maxMemory() / 1024,
            lowRamDevice = am?.isLowRamDevice ?: false,
        )
    }

    companion object {
        /** Sets the screen name on the view hierarchy's metrics state. */
        fun setScreen(view: View, name: String?) {
            val holder = PerformanceMetricsState.getHolderForHierarchy(view)
            if (name == null) holder.state?.removeState(SCREEN_STATE_KEY) else holder.state?.putState(SCREEN_STATE_KEY, name)
        }
    }
}
