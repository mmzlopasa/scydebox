package scydebox.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import scydebox.core.designsystem.R

/** Geist and Geist Mono (SIL OFL), static weights 300–700 (ADR-0001). */
val Geist = FontFamily(
    Font(R.font.geist_light, FontWeight.Light),
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
    Font(R.font.geist_bold, FontWeight.Bold),
)

val GeistMono = FontFamily(
    Font(R.font.geist_mono_light, FontWeight.Light),
    Font(R.font.geist_mono_regular, FontWeight.Normal),
    Font(R.font.geist_mono_medium, FontWeight.Medium),
    Font(R.font.geist_mono_semibold, FontWeight.SemiBold),
    Font(R.font.geist_mono_bold, FontWeight.Bold),
)

private const val TABULAR = "tnum"

private val tight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

/** DESIGN.md §4. `label` is rendered in upper case by [scydebox.core.designsystem.component.HudLabel]. */
@Immutable
data class ScydeTypography(
    val displayXL: TextStyle = TextStyle(
        fontFamily = GeistMono, fontWeight = FontWeight.Light, fontSize = 72.sp, lineHeight = 72.sp,
        letterSpacing = (-0.02).em, fontFeatureSettings = TABULAR, lineHeightStyle = tight,
    ),
    val display: TextStyle = TextStyle(
        fontFamily = GeistMono, fontWeight = FontWeight.Normal, fontSize = 48.sp, lineHeight = 48.sp,
        letterSpacing = (-0.01).em, fontFeatureSettings = TABULAR, lineHeightStyle = tight,
    ),
    val headline: TextStyle = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp,
        letterSpacing = (-0.01).em,
    ),
    val title: TextStyle = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp,
    ),
    val body: TextStyle = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp,
    ),
    val label: TextStyle = TextStyle(
        fontFamily = Geist, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp,
        letterSpacing = 0.08.em,
    ),
    val micro: TextStyle = TextStyle(
        fontFamily = GeistMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp,
        fontFeatureSettings = TABULAR,
    ),
)
