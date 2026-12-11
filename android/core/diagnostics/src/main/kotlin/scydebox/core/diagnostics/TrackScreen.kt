package scydebox.core.diagnostics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/** Every screen calls this once so JankStats attributes frames to it (CLAUDE.md rule 21). */
@Composable
fun TrackScreen(name: String) {
    val view = LocalView.current
    DisposableEffect(view, name) {
        Diagnostics.setScreen(view, name)
        onDispose { Diagnostics.setScreen(view, null) }
    }
}
