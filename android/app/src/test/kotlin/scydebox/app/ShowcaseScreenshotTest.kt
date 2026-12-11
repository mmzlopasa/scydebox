package scydebox.app

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import scydebox.app.nav.Destination
import scydebox.app.showcase.DemoFeed
import scydebox.core.designsystem.theme.AccentPreset
import scydebox.core.designsystem.theme.ScydeSettings
import scydebox.core.designsystem.theme.ScydeTheme
import scydebox.core.diagnostics.DeviceInfo
import scydebox.core.diagnostics.DiagnosticsSnapshot
import scydebox.core.diagnostics.JankAggregator
import scydebox.core.diagnostics.MemoryInfo

/** Full-screen captures at the tablet's worst case: 1340×800 px, density 1.5 → 893×533 dp. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w893dp-h533dp-land-hdpi", sdk = [34], application = Application::class)
class ShowcaseScreenshotTest {

    // Reduce motion = snap: screenshots show the settled state, not a frame mid-animation.
    private val settings = ScydeSettings(reduceMotion = true)

    private fun frame() = mutableStateOf(DemoFeed().next())

    private fun capture(name: String, destination: Destination, s: ScydeSettings = settings, diagnostics: DiagnosticsSnapshot? = null) =
        captureRoboImage("src/test/screenshots/$name.png") {
            ScydeTheme(s) {
                ScydeboxRoot(destination, frame(), diagnostics, RootActions())
            }
        }

    @Test fun showcase() = capture("Showcase", Destination.Home)

    @Test fun showcase_ember() = capture("Showcase_Ember", Destination.Home, settings.copy(accent = AccentPreset.Ember.color))

    @Test fun showcase_liteEffects() = capture("Showcase_Lite", Destination.Home, settings.copy(liteEffects = true))

    @Test fun placeholder() = capture("Placeholder_Deck", Destination.Deck)

    @Test fun diagnostics_collecting() = capture("Diagnostics_collecting", Destination.Diagnostics)

    @Test fun diagnostics_ready() = capture("Diagnostics_ready", Destination.Diagnostics, diagnostics = sampleSnapshot())

    private fun sampleSnapshot(): DiagnosticsSnapshot {
        val jank = JankAggregator().apply {
            repeat(3_570) { record("showcase", 16_600_000, false) }
            repeat(64) { record("showcase", 41_000_000, true) }
            repeat(400) { record("diagnostics", 16_600_000, false) }
            repeat(30) { record("diagnostics", 52_000_000, true) }
            repeat(12) { record("deck", 16_600_000, false) }
        }
        return DiagnosticsSnapshot(
            appVersion = "0.0.42-edge+abc1234",
            appVersionCode = 42,
            device = DeviceInfo("Example Tab", "15", 35, 1340, 800, 1.5f, 893, 533, 60f),
            memory = MemoryInfo(pssKb = 182_000, javaHeapUsedKb = 41_000, javaHeapMaxKb = 256_000, lowRamDevice = false),
            coldStartMs = 1_120,
            screens = jank.snapshot(),
            trackingSeconds = 61,
        )
    }
}
