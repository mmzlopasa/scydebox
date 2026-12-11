package scydebox.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import scydebox.core.designsystem.icon.ScydeIcons
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeSpacing
import scydebox.core.designsystem.theme.ScydeTheme

enum class LinkStatus { Connected, Usb, Degraded, Offline }

enum class SwitcherState { Single, Multiple, Switching, NoneOnline }

@Immutable
data class StatusStripState(
    val clock: String,
    val pcName: String?,
    val switcher: SwitcherState,
    val link: LinkStatus,
    val pingMs: Int?,
    val onAir: Boolean = false,
    val alarms: Int = 0,
)

/**
 * Top strip, 32 dp (DESIGN.md §8/§9): clock · PcSwitcher · link (Wi-Fi/USB + ping) · ON AIR · alarms.
 * Degraded turns the strip amber; Offline is calm grey with a text label, never color alone.
 */
@Composable
fun StatusStrip(
    state: StatusStripState,
    modifier: Modifier = Modifier,
    onSwitcherClick: () -> Unit = {},
) {
    val type = ScydeTheme.type
    val degradedTint = if (state.link == LinkStatus.Degraded) ScydeColors.Warn.copy(alpha = 0.08f) else Color.Transparent
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(ScydeSpacing.statusStrip)
            .background(degradedTint)
            .drawBehind {
                drawLine(ScydeColors.Hairline, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx())
            }
            .padding(horizontal = ScydeSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.sm),
    ) {
        ScydeText(state.clock, style = type.micro.copy(fontSize = type.body.fontSize), color = ScydeColors.TextPrimary, maxLines = 1)
        Dot()
        PcSwitcher(state.pcName, state.switcher, onClick = onSwitcherClick)
        Dot()
        LinkIndicator(state.link, state.pingMs)
        Spacer(Modifier.weight(1f))
        if (state.onAir) OnAirBadge()
        if (state.alarms > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ScydeIcon(ScydeIcons.Alert, contentDescription = "Alarms", tint = ScydeColors.Warn, size = 16.dp)
                ScydeText(state.alarms.toString(), style = type.micro, color = ScydeColors.Warn)
            }
        }
    }
}

@Composable
private fun Dot() {
    Box(Modifier.size(3.dp).clip(ScydeTheme.shapes.pill).background(ScydeColors.TextDisabled))
}

/** Active PC name with a chevron; tap opens the paired PC list (Phase 1). */
@Composable
fun PcSwitcher(
    pcName: String?,
    state: SwitcherState,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val type = ScydeTheme.type
    val (text, color) = when (state) {
        SwitcherState.NoneOnline -> "No PC online" to ScydeColors.TextTertiary
        SwitcherState.Switching -> "Switching to ${pcName.orEmpty()}…" to ScydeColors.TextSecondary
        else -> (pcName ?: "—") to ScydeColors.TextPrimary
    }
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(ScydeTheme.shapes.sm)
            .clickable(enabled = state != SwitcherState.Single || pcName != null, role = Role.DropdownList, onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ScydeText(text, style = type.label.copy(letterSpacing = type.body.letterSpacing, fontSize = type.micro.fontSize * 1.2f), color = color, maxLines = 1)
        if (state == SwitcherState.Multiple || state == SwitcherState.Switching) {
            ScydeIcon(ScydeIcons.ChevronDown, contentDescription = "Switch PC", tint = ScydeColors.TextTertiary, size = 16.dp)
        }
    }
}

@Composable
private fun LinkIndicator(link: LinkStatus, pingMs: Int?) {
    val type = ScydeTheme.type
    val (icon, color, text) = when (link) {
        LinkStatus.Connected -> Triple(ScydeIcons.Wifi, ScydeColors.TextSecondary, pingMs?.let { "Wi-Fi $it ms" } ?: "Wi-Fi")
        LinkStatus.Usb -> Triple(ScydeIcons.Usb, ScydeColors.TextSecondary, pingMs?.let { "USB $it ms" } ?: "USB")
        LinkStatus.Degraded -> Triple(ScydeIcons.Wifi, ScydeColors.Warn, pingMs?.let { "Degraded $it ms" } ?: "Degraded")
        LinkStatus.Offline -> Triple(ScydeIcons.Error, ScydeColors.TextTertiary, "Offline")
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ScydeIcon(icon, contentDescription = null, tint = color, size = 16.dp)
        ScydeText(text, style = type.micro, color = color, maxLines = 1)
    }
}

@Composable
private fun OnAirBadge() {
    val shape = ScydeTheme.shapes.pill
    Row(
        modifier = Modifier
            .clip(shape)
            .background(ScydeColors.Crit.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(6.dp).clip(shape).background(ScydeColors.Crit))
        HudLabel("On air", color = ScydeColors.Crit)
    }
    Spacer(Modifier.width(2.dp))
}
