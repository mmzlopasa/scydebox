package scydebox.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** DESIGN.md §3. The only place in the app with color literals. */
object ScydeColors {
    // Surfaces
    val Void = Color(0xFF05060A)
    val Base = Color(0xFF0B0D12)
    val Surface1 = Color(0xFF11141B)
    val Surface2 = Color(0xFF171B24)
    val Surface3 = Color(0xFF1F2430)
    val Hairline = Color.White.copy(alpha = 0.07f)
    val SheenTop = Color.White.copy(alpha = 0.04f)
    val SheenBottom = Color.White.copy(alpha = 0f)

    /** Glass = surface1 @ 92 % over the static aurora (DESIGN.md §7). */
    val Glass = Surface1.copy(alpha = 0.92f)

    // Text
    val TextPrimary = Color(0xFFF3F5F9)
    val TextSecondary = Color(0xFFA4ABBA)
    val TextTertiary = Color(0xFF687083)
    val TextDisabled = Color(0xFF454B59)

    // Semantic
    val Ok = Color(0xFF34D399)
    val Warn = Color(0xFFFBBF24)
    val Crit = Color(0xFFF43F5E)

    // Data series (first slot is the live accent)
    val Series2 = Color(0xFF9C7BFF)
    val Series3 = Color(0xFFFBBF24)
    val Series4 = Color(0xFFA4ABBA)

    /** Alpha of the accent at the centre of a glow (DESIGN.md §7). */
    const val GLOW_ALPHA = 0.35f

    /** Stale data (DESIGN.md §9: data older than 5 s). */
    const val STALE_ALPHA = 0.5f

    private val heatStops = listOf(
        30f to Color(0xFF4FD8FF),
        60f to Color(0xFFA3E635),
        75f to Color(0xFFFBBF24),
        90f to Color(0xFFF43F5E),
    )

    /** heatRamp: 30 °C ion → 60 °C lime → 75 °C amber → 90 °C crit, clamped at both ends. */
    fun heat(celsius: Float): Color {
        if (celsius <= heatStops.first().first) return heatStops.first().second
        if (celsius >= heatStops.last().first) return heatStops.last().second
        val i = heatStops.indexOfFirst { it.first >= celsius }
        val (t0, c0) = heatStops[i - 1]
        val (t1, c1) = heatStops[i]
        return lerp(c0, c1, (celsius - t0) / (t1 - t0))
    }
}

/** User-selectable accent presets (DESIGN.md §3). Ion is the default. */
@Immutable
enum class AccentPreset(val color: Color) {
    Ion(Color(0xFF4FD8FF)),
    Volt(Color(0xFFC8FF4D)),
    Ember(Color(0xFFFF7A3C)),
    Plasma(Color(0xFF9C7BFF)),
    Rosso(Color(0xFFFF3B4E)),
}
