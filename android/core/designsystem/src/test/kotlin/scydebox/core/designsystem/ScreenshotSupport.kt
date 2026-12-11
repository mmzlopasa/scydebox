package scydebox.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import scydebox.core.designsystem.theme.ScydeSettings
import scydebox.core.designsystem.theme.ScydeTheme
import scydebox.core.designsystem.util.AuroraBackground

/** Tablet worst case (DESIGN.md §2): 1340×800 px at density 1.5 → 893×533 dp, landscape. */
const val TABLET_QUALIFIERS = "w893dp-h533dp-land-hdpi"

/** Renders [content] on the app background and records `src/test/screenshots/<name>.png`. */
fun snap(name: String, settings: ScydeSettings = ScydeSettings(), content: @Composable () -> Unit) {
    captureRoboImage("src/test/screenshots/$name.png") {
        ScydeTheme(settings) {
            AuroraBackground {
                Box(Modifier.padding(24.dp)) { content() }
            }
        }
    }
}
