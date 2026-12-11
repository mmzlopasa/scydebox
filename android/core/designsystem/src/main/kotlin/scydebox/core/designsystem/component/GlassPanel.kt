package scydebox.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeSpacing
import scydebox.core.designsystem.theme.ScydeTheme
import scydebox.core.designsystem.util.sheen
import scydebox.core.designsystem.util.themedGlow

enum class PanelState { Default, Highlighted, Alert }

/**
 * Base container (DESIGN.md §7 "glass"): surface1 @ 92 % over the static aurora,
 * 1 dp hairline, top sheen. Highlighted = accent hairline + glow; Alert = crit.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    state: PanelState = PanelState.Default,
    contentPadding: PaddingValues = PaddingValues(ScydeSpacing.md),
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = ScydeTheme.shapes.panel
    val edge: Color = when (state) {
        PanelState.Default -> ScydeColors.Hairline
        PanelState.Highlighted -> ScydeTheme.accent.copy(alpha = 0.45f)
        PanelState.Alert -> ScydeColors.Crit.copy(alpha = 0.6f)
    }
    val glowModifier = when (state) {
        PanelState.Default -> Modifier
        PanelState.Highlighted -> Modifier.themedGlow(spread = ScydeSpacing.md)
        PanelState.Alert -> Modifier.themedGlow(color = ScydeColors.Crit, spread = ScydeSpacing.md)
    }
    Box(
        modifier = modifier
            .then(glowModifier)
            .clip(shape)
            .background(ScydeColors.Glass)
            .sheen()
            .border(ScydeSpacing.hairline, edge, shape)
            .padding(contentPadding),
        content = content,
    )
}
