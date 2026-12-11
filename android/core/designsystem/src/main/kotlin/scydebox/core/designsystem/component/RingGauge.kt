package scydebox.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeMotion
import scydebox.core.designsystem.theme.ScydeTheme
import kotlin.math.roundToInt

enum class GaugeState { Normal, Warn, Crit, Stale }

private const val SWEEP = 270f
private const val START = 135f

/**
 * 270° arc gauge (DESIGN.md §8). Arc color comes from heatRamp([temperatureC]) when known.
 * The animated value is read only in the draw phase; the centre number recomposes on change.
 */
@Composable
fun RingGauge(
    value: Float,
    label: String,
    modifier: Modifier = Modifier,
    unit: String = "%",
    max: Float = 100f,
    temperatureC: Float? = null,
    state: GaugeState = GaugeState.Normal,
    size: Dp = 168.dp,
    numberStyle: TextStyle = ScydeTheme.type.display,
) {
    val reduced = ScydeTheme.reduceMotion
    val anim = remember { Animatable(value.coerceIn(0f, max)) }
    LaunchedEffect(value) { anim.animateTo(value.coerceIn(0f, max), ScydeMotion.data(reduced)) }

    val arcColor: Color = when (state) {
        GaugeState.Crit -> ScydeColors.Crit
        GaugeState.Warn -> ScydeColors.Warn
        GaugeState.Stale -> ScydeColors.TextTertiary
        GaugeState.Normal -> temperatureC?.let(ScydeColors::heat) ?: ScydeTheme.accent
    }
    val stroke = 10.dp

    Box(
        modifier = modifier
            .size(size)
            .aspectRatio(1f)
            .alpha(if (state == GaugeState.Stale) ScydeColors.STALE_ALPHA else 1f)
            .drawWithCache {
                val w = stroke.toPx()
                val inset = w / 2f
                val arcSize = Size(this.size.width - w, this.size.height - w)
                val topLeft = Offset(inset, inset)
                val trackStroke = Stroke(width = w, cap = StrokeCap.Round)
                val tickStroke = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
                onDrawBehind {
                    drawArc(ScydeColors.Surface3, START, SWEEP, false, topLeft, arcSize, style = trackStroke)
                    val fraction = anim.value / max
                    if (fraction > 0f) {
                        // Soft under-stroke as a cheap glow (no blur).
                        drawArc(
                            arcColor.copy(alpha = 0.18f), START, SWEEP * fraction, false, topLeft, arcSize,
                            style = Stroke(width = w * 2.2f, cap = StrokeCap.Round),
                        )
                        drawArc(arcColor, START, SWEEP * fraction, false, topLeft, arcSize, style = trackStroke)
                    }
                    // Quarter ticks inside the track.
                    val r = this.size.minDimension / 2f - w * 1.9f
                    val c = center
                    for (i in 0..4) {
                        val deg = Math.toRadians((START + SWEEP * i / 4f).toDouble())
                        val dir = Offset(kotlin.math.cos(deg).toFloat(), kotlin.math.sin(deg).toFloat())
                        drawLine(ScydeColors.TextDisabled, c + dir * r, c + dir * (r - 6.dp.toPx()), tickStroke.width)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.Bottom) {
                ScydeText(
                    text = value.roundToInt().toString(),
                    style = numberStyle,
                    color = if (state == GaugeState.Crit) ScydeColors.Crit else ScydeColors.TextPrimary,
                    maxLines = 1,
                )
                ScydeText(
                    text = unit,
                    style = ScydeTheme.type.micro,
                    color = ScydeColors.TextTertiary,
                    modifier = Modifier.offset(x = 2.dp, y = (-6).dp),
                )
            }
            HudLabel(if (state == GaugeState.Stale) "$label · stale" else label)
        }
    }
}
