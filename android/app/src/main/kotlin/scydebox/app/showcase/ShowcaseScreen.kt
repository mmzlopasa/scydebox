package scydebox.app.showcase

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import scydebox.core.designsystem.component.DeckTile
import scydebox.core.designsystem.component.GaugeState
import scydebox.core.designsystem.component.GlassPanel
import scydebox.core.designsystem.component.HudLabel
import scydebox.core.designsystem.component.PanelState
import scydebox.core.designsystem.component.PillStatus
import scydebox.core.designsystem.component.RingGauge
import scydebox.core.designsystem.component.ScydeIcon
import scydebox.core.designsystem.component.ScydeText
import scydebox.core.designsystem.component.Sparkline
import scydebox.core.designsystem.component.StatusPill
import scydebox.core.designsystem.component.TileState
import scydebox.core.designsystem.icon.ScydeIcons
import scydebox.core.designsystem.theme.ScydeColors
import scydebox.core.designsystem.theme.ScydeMotion
import scydebox.core.designsystem.theme.ScydeSpacing
import scydebox.core.designsystem.theme.ScydeTheme
import scydebox.core.diagnostics.TrackScreen
import java.util.Locale

/**
 * Phase 0 Showcase: every design-system component on one screen with demo data that changes
 * twice a second. It approximates the Home layout (DESIGN.md §9) and is the jank benchmark.
 */
@Composable
fun ShowcaseScreen(frame: State<ShowcaseFrame>, modifier: Modifier = Modifier) {
    TrackScreen("showcase")
    val f = frame.value
    Column(
        modifier = modifier.fillMaxSize().padding(ScydeSpacing.edge),
        verticalArrangement = Arrangement.spacedBy(ScydeSpacing.gutter),
    ) {
        Row(Modifier.fillMaxWidth().weight(1.1f), horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.gutter)) {
            EnterIn(0, Modifier.weight(1f).fillMaxHeight()) { ClockPanel(f) }
            EnterIn(1, Modifier.weight(1.25f).fillMaxHeight()) { VitalsPanel(f) }
            EnterIn(2, Modifier.weight(1.15f).fillMaxHeight()) { NowPlayingPanel(f) }
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.gutter)) {
            EnterIn(3, Modifier.weight(1.6f).fillMaxHeight()) { DeckMiniPanel(f) }
            EnterIn(4, Modifier.weight(1f).fillMaxHeight()) { NetworkPanel(frame) }
        }
    }
}

/** `enter` token: fade + 8 dp rise, 30 ms stagger. Only graphicsLayer properties animate. */
@Composable
private fun EnterIn(index: Int, modifier: Modifier, content: @Composable () -> Unit) {
    val reduced = ScydeTheme.reduceMotion
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, ScydeMotion.enter(reduced, index)) }
    val offsetPx = with(LocalDensity.current) { ScydeMotion.EnterOffset.toPx() }
    Box(
        modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * offsetPx
        },
    ) { content() }
}

@Composable
private fun ClockPanel(f: ShowcaseFrame) {
    GlassPanel(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(ScydeSpacing.xs)) {
                ScydeText(f.clock, style = ScydeTheme.type.displayXL, maxLines = 1)
                ScydeText(f.date, style = ScydeTheme.type.body, color = ScydeColors.TextSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.xs)) {
                ScydeIcon(ScydeIcons.Thermometer, contentDescription = null, size = 20.dp)
                ScydeText("Zagreb 3 °C · cloudy", style = ScydeTheme.type.micro, color = ScydeColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun VitalsPanel(f: ShowcaseFrame) {
    val gpuState = when {
        f.gpuTemp >= 85f -> GaugeState.Crit
        f.gpuTemp >= 75f -> GaugeState.Warn
        else -> GaugeState.Normal
    }
    GlassPanel(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(ScydeSpacing.sm)) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            GaugeWithMeta("CPU", f.cpuLoad, f.cpuTemp, "65 W", GaugeState.Normal)
            GaugeWithMeta("GPU", f.gpuLoad, f.gpuTemp, "98 W", gpuState)
        }
    }
}

@Composable
private fun GaugeWithMeta(label: String, load: Float, temp: Float, power: String, state: GaugeState) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        RingGauge(load, label, temperatureC = temp, state = state, size = 128.dp, numberStyle = ScydeTheme.type.headline.copy(fontFamily = scydebox.core.designsystem.theme.GeistMono, fontFeatureSettings = "tnum"))
        Row(horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.xs)) {
            ScydeText("${temp.toInt()} °C", style = ScydeTheme.type.micro, color = ScydeColors.heat(temp))
            ScydeText(power, style = ScydeTheme.type.micro, color = ScydeColors.TextTertiary)
        }
    }
}

@Composable
private fun NowPlayingPanel(f: ShowcaseFrame) {
    val accent = ScydeTheme.accent
    GlassPanel(Modifier.fillMaxSize(), state = PanelState.Default) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            HudLabel("Now playing")
            Row(horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                // Album-art placeholder: a static gradient tile (real art arrives in Phase 4).
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(ScydeTheme.shapes.sm)
                        .background(Brush.linearGradient(listOf(accent, ScydeColors.Series2))),
                ) {
                    ScydeIcon(ScydeIcons.Media, contentDescription = null, tint = ScydeColors.Void, modifier = Modifier.align(Alignment.Center))
                }
                Column(Modifier.weight(1f)) {
                    ScydeText("Midnight Telemetry", style = ScydeTheme.type.title, maxLines = 1)
                    ScydeText("Demo Artist", style = ScydeTheme.type.body, color = ScydeColors.TextSecondary, maxLines = 1)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val fraction = f.trackPositionS / f.trackDurationS.toFloat()
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(ScydeTheme.shapes.pill)
                        .background(ScydeColors.Surface3)
                        .drawBehind {
                            drawRect(accent, size = size.copy(width = size.width * fraction))
                        },
                )
                Row {
                    ScydeText(mmss(f.trackPositionS), style = ScydeTheme.type.micro, color = ScydeColors.TextTertiary)
                    Spacer(Modifier.weight(1f))
                    ScydeText(mmss(f.trackDurationS), style = ScydeTheme.type.micro, color = ScydeColors.TextTertiary)
                }
            }
        }
    }
}

@Composable
private fun DeckMiniPanel(f: ShowcaseFrame) {
    GlassPanel(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(ScydeSpacing.sm)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(ScydeSpacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HudLabel("Deck · favourites", Modifier.weight(1f))
                StatusPill(PillStatus.Online, "Demo")
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.xs)) {
                DeckTile("Record", ScydeIcons.Video, Modifier.weight(1f).fillMaxHeight(), if (f.recording) TileState.On else TileState.Idle)
                DeckTile("Mic", ScydeIcons.Mic, Modifier.weight(1f).fillMaxHeight(), if (f.micOn) TileState.On else TileState.Off)
                DeckTile("Remote", ScydeIcons.Display, Modifier.weight(1f).fillMaxHeight())
                DeckTile("Snap", ScydeIcons.Camera, Modifier.weight(1f).fillMaxHeight(), badge = "2")
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.xs)) {
                DeckTile("CPU", ScydeIcons.Cpu, Modifier.weight(1f).fillMaxHeight(), liveValue = "${f.cpuTemp.toInt()}°")
                DeckTile("Render", ScydeIcons.Zap, Modifier.weight(1f).fillMaxHeight(), TileState.Running)
                DeckTile("Terminal", ScydeIcons.Terminal, Modifier.weight(1f).fillMaxHeight(), TileState.Disabled)
                DeckTile("Shutdown", ScydeIcons.Power, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun NetworkPanel(frame: State<ShowcaseFrame>) {
    val f = frame.value
    GlassPanel(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(ScydeSpacing.xs)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.sm)) {
                HudLabel("Net")
                ScydeText("↓ ${f.downMbps.toInt()} Mb/s", style = ScydeTheme.type.micro, color = ScydeColors.TextPrimary)
                ScydeText("↑ ${f.upMbps.toInt()} Mb/s", style = ScydeTheme.type.micro, color = ScydeColors.Series2)
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                // Samples are read in the draw phase: a new frame redraws, it does not recompose.
                Sparkline({ frame.value.netDown }, Modifier.fillMaxSize(), min = 0f)
                Sparkline({ frame.value.netUp }, Modifier.fillMaxSize(), color = ScydeColors.Series2, min = 0f, max = 80f, fill = false)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ScydeSpacing.sm)) {
                HudLabel("Ping")
                ScydeText("gw ${f.pingGatewayMs} ms", style = ScydeTheme.type.micro, color = ScydeColors.TextSecondary)
                ScydeText("public ${f.pingPublicMs} ms", style = ScydeTheme.type.micro, color = ScydeColors.TextSecondary)
            }
        }
    }
}

private fun mmss(s: Int) = String.format(Locale.US, "%d:%02d", s / 60, s % 60)
