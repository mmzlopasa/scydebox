package scydebox.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import scydebox.core.designsystem.icon.ScydeIcons
import scydebox.core.designsystem.theme.GeistMono
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeMotion
import scydebox.core.designsystem.theme.ScydeSpacing
import scydebox.core.designsystem.theme.ScydeTheme
import scydebox.core.designsystem.util.pressScale
import scydebox.core.designsystem.util.themedGlow

enum class TileState { Idle, Pressed, On, Off, Running, Error, Disabled, Edit }

/**
 * Deck key (DESIGN.md §8). Light only means something: On glows in the accent,
 * Error is crit, everything else is calm. [holdProgress] (0..1) draws the hold-to-confirm ring
 * and is read in the draw phase.
 */
@Composable
fun DeckTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    state: TileState = TileState.Idle,
    liveValue: String? = null,
    badge: String? = null,
    holdProgress: () -> Float = { 0f },
    onClick: () -> Unit = {},
) {
    val accent = ScydeTheme.accent
    val reduced = ScydeTheme.reduceMotion
    val shape = ScydeTheme.shapes.tile
    val interaction = remember { MutableInteractionSource() }
    val enabled = state != TileState.Disabled && state != TileState.Edit
    val pressed by interaction.collectIsPressedAsState()

    val fill by animateColorAsState(
        targetValue = when (state) {
            TileState.Pressed -> ScydeColors.Surface3
            TileState.Idle, TileState.Off, TileState.Running -> if (pressed) ScydeColors.Surface3 else ScydeColors.Surface1
            TileState.On -> lerpOver(ScydeColors.Surface1, accent, 0.14f)
            TileState.Error -> lerpOver(ScydeColors.Surface1, ScydeColors.Crit, 0.10f)
            else -> ScydeColors.Surface1
        },
        animationSpec = ScydeMotion.toggle(reduced),
        label = "tileFill",
    )
    val edge = when (state) {
        TileState.On -> accent.copy(alpha = 0.55f)
        TileState.Running -> accent.copy(alpha = 0.35f)
        TileState.Error -> ScydeColors.Crit.copy(alpha = 0.6f)
        else -> ScydeColors.Hairline
    }
    val iconTint = when (state) {
        TileState.On, TileState.Running -> accent
        TileState.Error -> ScydeColors.Crit
        TileState.Disabled -> ScydeColors.TextDisabled
        TileState.Off -> ScydeColors.TextTertiary
        else -> ScydeColors.TextPrimary
    }
    val stateText = when (state) {
        TileState.On -> "on"
        TileState.Off -> "off"
        TileState.Running -> "running"
        TileState.Error -> "error"
        TileState.Disabled -> "unavailable"
        else -> null
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = ScydeSpacing.touchMin, minHeight = ScydeSpacing.touchMin)
            .pressScale(interaction, enabled)
            .then(if (state == TileState.On) Modifier.themedGlow(spread = 14.dp) else Modifier)
            .alpha(if (state == TileState.Disabled) 0.55f else 1f)
            .clip(shape)
            .background(fill)
            .border(ScydeSpacing.hairline, edge, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
                if (stateText != null) stateDescription = stateText
            }
            .holdRing(holdProgress, accent)
            .then(if (state == TileState.Edit) Modifier.editOutline() else Modifier)
            .padding(ScydeSpacing.sm),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            if (liveValue != null) {
                ScydeText(liveValue, style = ScydeTheme.type.title.copy(fontFamily = GeistMono, fontFeatureSettings = "tnum"), color = iconTint, maxLines = 1)
            } else {
                ScydeIcon(icon, contentDescription = null, tint = iconTint, size = 32.dp)
            }
            ScydeText(
                text = label,
                style = ScydeTheme.type.label.copy(textAlign = TextAlign.Center, letterSpacing = ScydeTheme.type.body.letterSpacing),
                color = if (state == TileState.Disabled) ScydeColors.TextDisabled else ScydeColors.TextSecondary,
                maxLines = 2,
            )
        }
        when {
            state == TileState.Error -> CornerMark(Modifier.align(Alignment.TopEnd)) {
                ScydeIcon(ScydeIcons.Alert, contentDescription = null, tint = ScydeColors.Crit, size = 16.dp)
            }
            state == TileState.Running -> CornerMark(Modifier.align(Alignment.TopEnd)) {
                HudLabel("run", color = accent)
            }
            state == TileState.Off -> CornerMark(Modifier.align(Alignment.TopEnd)) {
                HudLabel("off")
            }
            state == TileState.Disabled -> CornerMark(Modifier.align(Alignment.TopEnd)) {
                HudLabel("n/a", color = ScydeColors.TextDisabled)
            }
            badge != null -> CornerMark(Modifier.align(Alignment.TopEnd)) {
                Box(
                    Modifier
                        .clip(ScydeTheme.shapes.pill)
                        .background(accent)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    ScydeText(badge, style = ScydeTheme.type.micro, color = ScydeColors.Void, maxLines = 1)
                }
            }
        }
        if (state == TileState.Edit) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .size(10.dp)
                    .clip(ScydeTheme.shapes.pill)
                    .background(ScydeColors.TextSecondary),
            )
        }
    }
}

@Composable
private fun CornerMark(modifier: Modifier, content: @Composable () -> Unit) {
    // Sits in the tile's padding so it never overlaps the centred icon on short tiles.
    Box(modifier.offset(x = 6.dp, y = (-6).dp)) { content() }
}

private fun lerpOver(base: Color, tint: Color, amount: Float): Color =
    androidx.compose.ui.graphics.lerp(base, tint, amount)

/** holdConfirm: an accent ring that closes around the tile while held. */
private fun Modifier.holdRing(progress: () -> Float, color: Color): Modifier = drawWithCache {
    val w = 3.dp.toPx()
    val radius = CornerRadius(20.dp.toPx())
    onDrawWithContent {
        drawContent()
        val p = progress().coerceIn(0f, 1f)
        if (p > 0f) {
            val inset = w / 2f
            val perimeter = 2 * (size.width + size.height)
            drawRoundRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                cornerRadius = radius,
                style = Stroke(
                    width = w,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(perimeter * p, perimeter), 0f),
                ),
            )
        }
    }
}

/** Edit mode: dashed outline instead of jiggle (no infinite animation needed). */
private fun Modifier.editOutline(): Modifier = drawWithCache {
    val w = 1.5.dp.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
    val r = CornerRadius(18.dp.toPx())
    onDrawWithContent {
        drawContent()
        drawRoundRect(
            color = ScydeColors.TextSecondary,
            topLeft = androidx.compose.ui.geometry.Offset(w * 2, w * 2),
            size = androidx.compose.ui.geometry.Size(size.width - w * 4, size.height - w * 4),
            cornerRadius = r,
            style = Stroke(width = w, pathEffect = dash),
        )
    }
}
