package scydebox.core.designsystem.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** App-level visual settings, owned by Settings (DESIGN.md §6–7). */
@Immutable
data class ScydeSettings(
    val accent: Color = AccentPreset.Ion.color,
    /** "Reduce motion" switch in app settings. */
    val reduceMotion: Boolean = false,
    /** "Lite effects": no aurora, glow or grain. */
    val liteEffects: Boolean = false,
)

private val LocalSettings = staticCompositionLocalOf { ScydeSettings() }
// Not static: the accent animates (accentShift), so only readers recompose.
private val LocalAccent = compositionLocalOf { AccentPreset.Ion.color }
private val LocalTypography = staticCompositionLocalOf { ScydeTypography() }
private val LocalShapes = staticCompositionLocalOf { ScydeShapes() }

object ScydeTheme {
    val accent: Color
        @Composable get() = LocalAccent.current
    val settings: ScydeSettings
        @Composable get() = LocalSettings.current
    val type: ScydeTypography
        @Composable get() = LocalTypography.current
    val shapes: ScydeShapes
        @Composable get() = LocalShapes.current
    val reduceMotion: Boolean
        @Composable get() = LocalSettings.current.reduceMotion
    val liteEffects: Boolean
        @Composable get() = LocalSettings.current.liteEffects
}

@Composable
fun ScydeTheme(
    settings: ScydeSettings = ScydeSettings(),
    content: @Composable () -> Unit,
) {
    // accentShift: the accent tweens (e.g. when Media derives it from album art).
    val accent by animateColorAsState(
        targetValue = settings.accent,
        animationSpec = ScydeMotion.accentShift(settings.reduceMotion),
        label = "accent",
    )
    CompositionLocalProvider(
        LocalSettings provides settings,
        LocalAccent provides accent,
        LocalTypography provides ScydeTypography(),
        LocalShapes provides ScydeShapes(),
        LocalTextSelectionColors provides TextSelectionColors(accent, accent.copy(alpha = 0.3f)),
        content = content,
    )
}
