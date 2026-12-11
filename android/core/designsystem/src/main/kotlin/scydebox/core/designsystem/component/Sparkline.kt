package scydebox.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeTheme

enum class SparkState { Live, Paused, Stale }

/** Max points per sparkline (DESIGN.md §7). */
const val SPARKLINE_MAX_POINTS = 120

/**
 * Line + gradient fill. Paths are allocated once per size inside drawWithCache and rewound
 * (not reallocated) every time [values] changes. [values] is a lambda so the samples are
 * read in the draw phase: a new sample invalidates drawing only, never composition.
 */
@Composable
fun Sparkline(
    values: () -> FloatArray,
    modifier: Modifier = Modifier,
    color: Color = ScydeTheme.accent,
    state: SparkState = SparkState.Live,
    min: Float? = null,
    max: Float? = null,
    fill: Boolean = true,
) {
    val lineColor = if (state == SparkState.Stale) ScydeColors.TextTertiary else color
    Box(
        modifier
            .alpha(if (state == SparkState.Stale) ScydeColors.STALE_ALPHA else 1f)
            .drawWithCache {
                val line = Path()
                val area = Path()
                val stroke = Stroke(width = 1.75.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val fillBrush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0f)))
                onDrawBehind {
                    val data = values()
                    val n = minOf(data.size, SPARKLINE_MAX_POINTS)
                    if (n < 2) return@onDrawBehind
                    val start = data.size - n
                    var lo = min ?: Float.MAX_VALUE
                    var hi = max ?: -Float.MAX_VALUE
                    if (min == null || max == null) {
                        for (i in start until data.size) {
                            if (min == null) lo = minOf(lo, data[i])
                            if (max == null) hi = maxOf(hi, data[i])
                        }
                    }
                    val range = (hi - lo).takeIf { it > 0f } ?: 1f
                    val pad = stroke.width
                    val h = size.height - pad * 2
                    val dx = size.width / (n - 1)
                    line.rewind()
                    area.rewind()
                    for (i in 0 until n) {
                        val x = i * dx
                        val y = pad + h - ((data[start + i] - lo) / range).coerceIn(0f, 1f) * h
                        if (i == 0) line.moveTo(x, y) else line.lineTo(x, y)
                    }
                    if (fill) {
                        area.addPath(line)
                        area.lineTo(size.width, size.height)
                        area.lineTo(0f, size.height)
                        area.close()
                        drawPath(area, fillBrush)
                    }
                    drawPath(line, lineColor, style = stroke)
                    if (state == SparkState.Live) {
                        val lastY = pad + h - ((data.last() - lo) / range).coerceIn(0f, 1f) * h
                        drawCircle(lineColor, radius = 3.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width, lastY))
                    }
                }
            },
    )
}
