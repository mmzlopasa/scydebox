package scydebox.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import scydebox.core.designsystem.icon.ScydeIcons
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeSpacing
import scydebox.core.designsystem.theme.ScydeTheme

enum class PillStatus { Online, Warn, Crit, Offline }

/** Status is never color alone: always icon + text (DESIGN.md §3). */
@Composable
fun StatusPill(
    status: PillStatus,
    text: String,
    modifier: Modifier = Modifier,
) {
    val (color: Color, icon: ImageVector) = when (status) {
        PillStatus.Online -> ScydeColors.Ok to ScydeIcons.Ok
        PillStatus.Warn -> ScydeColors.Warn to ScydeIcons.Alert
        PillStatus.Crit -> ScydeColors.Crit to ScydeIcons.Alert
        PillStatus.Offline -> ScydeColors.TextTertiary to ScydeIcons.Error
    }
    val shape = ScydeTheme.shapes.pill
    Row(
        modifier = modifier
            .heightIn(min = 28.dp)
            .clip(shape)
            .background(color.copy(alpha = 0.12f))
            .border(ScydeSpacing.hairline, color.copy(alpha = 0.35f), shape)
            .padding(horizontal = 10.dp, vertical = ScydeSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ScydeIcon(icon, contentDescription = null, tint = color, size = 16.dp)
        HudLabel(text, color = color)
    }
}
