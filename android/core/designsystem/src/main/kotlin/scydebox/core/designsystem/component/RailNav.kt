package scydebox.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeMotion
import scydebox.core.designsystem.theme.ScydeSpacing
import scydebox.core.designsystem.theme.ScydeTheme
import scydebox.core.designsystem.util.pressScale

@Immutable
data class RailItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    /** UpdateBadge / alarm dot. */
    val badge: Boolean = false,
)

/**
 * Left rail, 72 dp (DESIGN.md §8). The active item gets an accent bar and a soft accent wash.
 * [bottom] items sit at the end (Settings).
 */
@Composable
fun RailNav(
    items: List<RailItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottom: List<RailItem> = emptyList(),
) {
    Column(
        modifier = modifier
            .width(ScydeSpacing.rail)
            .fillMaxHeight()
            .background(ScydeColors.Void)
            .drawBehind {
                drawLine(ScydeColors.Hairline, Offset(size.width - 0.5f, 0f), Offset(size.width - 0.5f, size.height), 1.dp.toPx())
            }
            .padding(vertical = ScydeSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ScydeSpacing.xxs),
    ) {
        items.forEach { RailButton(it, it.key == selectedKey, onSelect) }
        Spacer(Modifier.weight(1f))
        bottom.forEach { RailButton(it, it.key == selectedKey, onSelect) }
    }
}

@Composable
private fun RailButton(item: RailItem, selected: Boolean, onSelect: (String) -> Unit) {
    val accent = ScydeTheme.accent
    val interaction = remember { MutableInteractionSource() }
    val activeFraction by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = ScydeMotion.toggle(ScydeTheme.reduceMotion),
        label = "railActive",
    )
    Box(
        modifier = Modifier
            .size(ScydeSpacing.touchMin)
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Tab) { onSelect(item.key) }
            .semantics {
                contentDescription = item.label
                this.selected = selected
            }
            .drawWithCache {
                val wash = Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.16f), accent.copy(alpha = 0f)),
                    startX = 0f,
                    endX = size.width,
                )
                val barW = 3.dp.toPx()
                val barH = 28.dp.toPx()
                // The rail is 72 dp and the button 64 dp, centred: the bar hugs the rail's left edge.
                val railInset = (ScydeSpacing.rail - ScydeSpacing.touchMin).toPx() / 2f
                onDrawBehind {
                    val a = activeFraction
                    if (a > 0f) {
                        drawRect(wash, alpha = a)
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(-railInset, (size.height - barH * a) / 2f),
                            size = Size(barW, barH * a),
                            cornerRadius = CornerRadius(barW / 2f),
                            alpha = a,
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        ScydeIcon(
            icon = item.icon,
            contentDescription = null,
            tint = if (selected) accent else ScydeColors.TextTertiary,
            size = 24.dp,
        )
        if (item.badge) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .offset(x = 12.dp, y = (-12).dp)
                    .size(8.dp)
                    .clip(ScydeTheme.shapes.pill)
                    .background(accent),
            )
        }
    }
}
