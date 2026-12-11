package scydebox.core.diagnostics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import scydebox.core.designsystem.component.DeckTile
import scydebox.core.designsystem.component.GlassPanel
import scydebox.core.designsystem.component.HudLabel
import scydebox.core.designsystem.component.PanelState
import scydebox.core.designsystem.component.PillStatus
import scydebox.core.designsystem.component.ScydeText
import scydebox.core.designsystem.component.StatusPill
import scydebox.core.designsystem.component.TileState
import scydebox.core.designsystem.icon.ScydeIcons
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeSpacing
import scydebox.core.designsystem.theme.ScydeTheme
import java.util.Locale

/** Target from PLAN.md §6: < 5 % janky frames. */
const val JANK_BUDGET_PERCENT = 5.0

/** PSS budget from PLAN.md §6. */
const val PSS_BUDGET_MB = 250

/** Cold-start budget from PLAN.md §6. */
const val COLD_START_BUDGET_MS = 1500

/**
 * Diagnostics (DESIGN.md §8 DiagnosticsPanel, state "ready"). Stateless: the app feeds a snapshot
 * every second. Report/sending arrives in Phase 1.
 */
@Composable
fun DiagnosticsScreen(
    snapshot: DiagnosticsSnapshot?,
    liteEffects: Boolean,
    reduceMotion: Boolean,
    onToggleLiteEffects: () -> Unit,
    onToggleReduceMotion: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TrackScreen("diagnostics")
    Row(
        modifier = modifier.fillMaxSize().padding(ScydeSpacing.edge),
        horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.gutter),
    ) {
        GlassPanel(Modifier.weight(1.3f).fillMaxHeight()) {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(ScydeSpacing.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScydeText("Frames per screen", style = ScydeTheme.type.title, modifier = Modifier.weight(1f))
                    snapshot?.let { HudLabel("${it.trackingSeconds} s tracked") }
                }
                val screens = snapshot?.screens.orEmpty()
                if (screens.isEmpty()) {
                    ScydeText("Collecting… open a few screens.", color = ScydeColors.TextSecondary)
                }
                JankHeader()
                screens.forEach { JankRow(it) }
                Spacer(Modifier.height(ScydeSpacing.xs))
                ScydeText(
                    "Budget: under ${JANK_BUDGET_PERCENT.toInt()} % janky frames per screen (PLAN.md §6).",
                    style = ScydeTheme.type.micro,
                    color = ScydeColors.TextTertiary,
                )
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(ScydeSpacing.gutter)) {
            GlassPanel(Modifier.fillMaxWidth().weight(1f)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScydeText("Device", style = ScydeTheme.type.title)
                    snapshot?.let { s ->
                        KeyValue("App", "${s.appVersion} (${s.appVersionCode})")
                        KeyValue("Model", s.device.model)
                        KeyValue("Android", "${s.device.androidRelease} · API ${s.device.sdkInt}")
                        KeyValue("Screen", "${s.device.widthPx}×${s.device.heightPx} px · ${fmt(s.device.density)}×")
                        KeyValue("Layout", "${s.device.widthDp}×${s.device.heightDp} dp · ${fmt(s.device.refreshRateHz, 0)} Hz")
                        KeyValue(
                            "Cold start",
                            s.coldStartMs?.let { "$it ms" } ?: "—",
                            warn = (s.coldStartMs ?: 0) > COLD_START_BUDGET_MS,
                        )
                        s.memory?.let { m ->
                            KeyValue("Memory PSS", "${m.pssKb / 1024} MB", warn = m.pssKb / 1024 > PSS_BUDGET_MB)
                            KeyValue("Java heap", "${m.javaHeapUsedKb / 1024} / ${m.javaHeapMaxKb / 1024} MB")
                        }
                    } ?: ScydeText("Collecting…", color = ScydeColors.TextSecondary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.gutter)) {
                DeckTile(
                    "Lite effects", ScydeIcons.Sparkles, Modifier.weight(1f).height(96.dp),
                    state = if (liteEffects) TileState.On else TileState.Off, onClick = onToggleLiteEffects,
                )
                DeckTile(
                    "Reduce motion", ScydeIcons.Play, Modifier.weight(1f).height(96.dp),
                    state = if (reduceMotion) TileState.On else TileState.Off, onClick = onToggleReduceMotion,
                )
                DeckTile("Reset counters", ScydeIcons.Diagnostics, Modifier.weight(1f).height(96.dp), onClick = onReset)
            }
            GlassPanel(Modifier.fillMaxWidth(), state = PanelState.Default) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.sm)) {
                    StatusPill(PillStatus.Offline, "Report")
                    ScydeText(
                        "Sending a sanitised report to GitHub arrives in Phase 1.",
                        style = ScydeTheme.type.micro,
                        color = ScydeColors.TextTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun JankHeader() {
    Row(Modifier.fillMaxWidth()) {
        HudLabel("Screen", Modifier.weight(1.4f))
        HudLabel("Frames", Modifier.weight(1f))
        HudLabel("Janky", Modifier.weight(1f))
        HudLabel("Worst", Modifier.weight(1f))
        HudLabel("Status", Modifier.width(96.dp))
    }
}

@Composable
private fun JankRow(s: JankAggregator.ScreenStats) {
    val t = ScydeTheme.type
    val over = s.jankPercent >= JANK_BUDGET_PERCENT
    Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
        ScydeText(s.screen, Modifier.weight(1.4f), maxLines = 1)
        ScydeText(s.frames.toString(), Modifier.weight(1f), style = t.micro, color = ScydeColors.TextSecondary)
        ScydeText(
            "${fmt(s.jankPercent)} %",
            Modifier.weight(1f),
            style = t.micro,
            color = if (over) ScydeColors.Warn else ScydeColors.TextPrimary,
        )
        ScydeText("${fmt(s.worstMs, 0)} ms", Modifier.weight(1f), style = t.micro, color = ScydeColors.TextSecondary)
        Row(Modifier.width(96.dp)) {
            if (s.frames < 60) {
                StatusPill(PillStatus.Offline, "Few")
            } else {
                StatusPill(if (over) PillStatus.Warn else PillStatus.Online, if (over) "Over" else "OK")
            }
        }
    }
}

@Composable
private fun KeyValue(key: String, value: String, warn: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        HudLabel(key, Modifier.width(110.dp))
        ScydeText(
            value,
            Modifier.weight(1f),
            style = ScydeTheme.type.micro.copy(textAlign = TextAlign.Start),
            color = if (warn) ScydeColors.Warn else ScydeColors.TextPrimary,
            maxLines = 1,
        )
    }
}

private fun fmt(v: Number, decimals: Int = 1): String = String.format(Locale.US, "%.${decimals}f", v.toDouble())
