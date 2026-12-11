package scydebox.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeTheme

/** Lucide icon at one of the DESIGN.md sizes (20 / 24 / 32 / 48 dp). */
@Composable
fun ScydeIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = ScydeColors.TextSecondary,
    size: Dp = 24.dp,
) {
    Image(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

/** Text with the design-system defaults (body, primary color, single line ellipsis optional). */
@Composable
fun ScydeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = ScydeTheme.type.body,
    color: Color = ScydeColors.TextPrimary,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = maxLines,
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
    )
}

/** HUD micro label: UPPER CASE, 12 sp / 500, tracking +8 % (DESIGN.md §4). */
@Composable
fun HudLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = ScydeColors.TextTertiary,
) {
    ScydeText(
        text = text.uppercase(),
        modifier = modifier,
        style = ScydeTheme.type.label,
        color = color,
        maxLines = 1,
    )
}
