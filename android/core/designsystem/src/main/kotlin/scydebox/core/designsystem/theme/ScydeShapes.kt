package scydebox.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Continuous-corner rectangle ("squircle", DESIGN.md §5). Each corner is one cubic that starts
 * [SMOOTHING]× the radius away from the corner, so curvature ramps in instead of jumping like a
 * circular arc. The path is built once per size by the outline cache of the caller.
 */
@Immutable
class SquircleShape(private val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { radius.toPx() }
        val p = minOf(r * SMOOTHING, size.minDimension / 2f)
        if (p <= 0f) return Outline.Rectangle(size.toRect())
        val k = p * HANDLE
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(p, 0f)
            lineTo(w - p, 0f)
            cubicTo(w - k, 0f, w, k, w, p)
            lineTo(w, h - p)
            cubicTo(w, h - k, w - k, h, w - p, h)
            lineTo(p, h)
            cubicTo(k, h, 0f, h - k, 0f, h - p)
            lineTo(0f, p)
            cubicTo(0f, k, k, 0f, p, 0f)
            close()
        }
        return Outline.Generic(path)
    }

    override fun equals(other: Any?) = other is SquircleShape && other.radius == radius
    override fun hashCode() = radius.hashCode()

    private fun Size.toRect() = androidx.compose.ui.geometry.Rect(0f, 0f, width, height)

    private companion object {
        const val SMOOTHING = 1.28f
        const val HANDLE = 0.2f
    }
}

@Immutable
data class ScydeShapes(
    val sm: Shape = SquircleShape(12.dp),
    val tile: Shape = SquircleShape(20.dp),
    val panel: Shape = SquircleShape(28.dp),
    val pill: Shape = RoundedCornerShape(percent = 50),
)

/** DESIGN.md §2 and §5. 4 dp grid. */
object ScydeSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp

    val rail = 72.dp
    val statusStrip = 32.dp
    val edge = 16.dp
    val gutter = 12.dp
    val hairline = 1.dp

    /** Minimum touch target: the tablet lies on the desk at arm's length. */
    val touchMin = 64.dp
}
