package scydebox.core.designsystem.util

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeTheme
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Glow (DESIGN.md §7): a radial gradient accent @ 35 % → transparent drawn *behind* the content.
 * No shadows, no blur. [alpha] is read in the draw phase, so animating it never recomposes.
 */
fun Modifier.glow(
    color: Color,
    spread: Dp = 24.dp,
    alpha: () -> Float = { 1f },
): Modifier = drawWithCache {
    // Elliptical halo that follows the element's aspect ratio: a circle scaled on X.
    val s = spread.toPx()
    val ry = size.height / 2f + s
    val rx = size.width / 2f + s
    val inner = (size.height / 2f) / ry
    val center = Offset(size.width / 2f, size.height / 2f)
    val brush = Brush.radialGradient(
        0f to color.copy(alpha = ScydeColors.GLOW_ALPHA),
        inner to color.copy(alpha = ScydeColors.GLOW_ALPHA * 0.6f),
        1f to color.copy(alpha = 0f),
        center = center,
        radius = ry,
    )
    onDrawBehind {
        val a = alpha()
        if (a > 0f) {
            scale(scaleX = rx / ry, scaleY = 1f, pivot = center) {
                drawCircle(brush, radius = ry, center = center, alpha = a)
            }
        }
    }
}

/** Glow that disappears under "Lite effects". */
@Composable
fun Modifier.themedGlow(color: Color = ScydeTheme.accent, spread: Dp = 24.dp, alpha: () -> Float = { 1f }): Modifier =
    if (ScydeTheme.liteEffects) this else glow(color, spread, alpha)

/** Sheen: white 4 % → 0 % on the top part of a panel (fake glass). */
fun Modifier.sheen(heightFraction: Float = 0.5f): Modifier = drawWithCache {
    val brush = Brush.verticalGradient(
        colors = listOf(ScydeColors.SheenTop, ScydeColors.SheenBottom),
        startY = 0f,
        endY = size.height * heightFraction,
    )
    onDrawWithContent {
        drawRect(brush, size = Size(size.width, size.height * heightFraction))
        drawContent()
    }
}

/**
 * Static aurora (DESIGN.md §7): 3 radial gradients rendered ONCE into a bitmap at 1/4 resolution
 * and drawn scaled up with bilinear filtering. Costs one bitmap per size, nothing per frame.
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = ScydeTheme.accent
    val lite = ScydeTheme.liteEffects
    Box(
        modifier = modifier.drawWithCache {
            val w = max(1, (size.width / 4f).roundToInt())
            val h = max(1, (size.height / 4f).roundToInt())
            val bitmap = if (lite) null else renderAurora(w, h, accent)
            onDrawBehind {
                drawRect(ScydeColors.Void)
                if (bitmap != null) {
                    drawImage(
                        image = bitmap,
                        srcSize = IntSize(w, h),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        filterQuality = FilterQuality.Low,
                    )
                }
            }
        },
        content = content,
    )
}

private fun renderAurora(w: Int, h: Int, accent: Color): ImageBitmap {
    val bitmap = ImageBitmap(w, h)
    val canvas = Canvas(bitmap)
    val scope = CanvasDrawScope()
    val size = Size(w.toFloat(), h.toFloat())
    scope.draw(androidx.compose.ui.unit.Density(1f), LayoutDirection.Ltr, canvas, size) {
        drawRect(ScydeColors.Void)
        blob(Offset(w * 0.12f, h * 0.05f), max(w, h) * 0.55f, accent.copy(alpha = 0.10f))
        blob(Offset(w * 0.92f, h * 0.95f), max(w, h) * 0.6f, ScydeColors.Series2.copy(alpha = 0.08f))
        blob(Offset(w * 0.6f, h * 0.35f), max(w, h) * 0.4f, ScydeColors.Base.copy(alpha = 0.6f))
    }
    return bitmap
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.blob(center: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = center, radius = radius),
        radius = radius,
        center = center,
    )
}
