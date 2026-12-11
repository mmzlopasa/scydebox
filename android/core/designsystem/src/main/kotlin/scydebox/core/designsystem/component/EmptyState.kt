package scydebox.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeSpacing
import scydebox.core.designsystem.theme.ScydeTheme

/** Icon, one sentence, at most one action (DESIGN.md §8). */
@Composable
fun EmptyState(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ScydeSpacing.md, Alignment.CenterVertically),
    ) {
        ScydeIcon(icon, contentDescription = null, tint = ScydeColors.TextTertiary, size = 48.dp)
        ScydeText(
            message,
            Modifier.widthIn(max = 420.dp),
            style = ScydeTheme.type.body.copy(textAlign = TextAlign.Center),
            color = ScydeColors.TextSecondary,
        )
        if (actionLabel != null && actionIcon != null) {
            DeckTile(actionLabel, actionIcon, Modifier.width(ScydeSpacing.touchMin * 3).height(ScydeSpacing.touchMin + 16.dp), onClick = onAction)
        }
    }
}
