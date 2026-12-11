package scydebox.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner
import scydebox.core.designsystem.component.DeckTile
import scydebox.core.designsystem.component.GaugeState
import scydebox.core.designsystem.component.GlassPanel
import scydebox.core.designsystem.component.HudLabel
import scydebox.core.designsystem.component.LinkStatus
import scydebox.core.designsystem.component.PanelState
import scydebox.core.designsystem.component.PillStatus
import scydebox.core.designsystem.component.RailItem
import scydebox.core.designsystem.component.RailNav
import scydebox.core.designsystem.component.RingGauge
import scydebox.core.designsystem.component.ScydeText
import scydebox.core.designsystem.component.SparkState
import scydebox.core.designsystem.component.Sparkline
import scydebox.core.designsystem.component.StatusPill
import scydebox.core.designsystem.component.StatusStrip
import scydebox.core.designsystem.component.StatusStripState
import scydebox.core.designsystem.component.SwitcherState
import scydebox.core.designsystem.component.TileState
import scydebox.core.designsystem.icon.ScydeIcons
import scydebox.core.designsystem.theme.AccentPreset
import scydebox.core.designsystem.theme.ScydeSettings
import scydebox.core.designsystem.theme.ScydeTheme
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = TABLET_QUALIFIERS, sdk = [34])
class ComponentScreenshotTest {

    private val wave = FloatArray(120) { i -> 40f + 25f * sin(i / 9f) + (i % 7) * 2f }

    @Test
    fun deckTile_allStates() = snap("DeckTile_states") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DeckTile("OBS Record", ScydeIcons.Video, Modifier.size(140.dp), TileState.Idle)
                DeckTile("Pressed", ScydeIcons.Play, Modifier.size(140.dp), TileState.Pressed)
                DeckTile("Mic", ScydeIcons.Mic, Modifier.size(140.dp), TileState.On)
                DeckTile("Mic", ScydeIcons.Mic, Modifier.size(140.dp), TileState.Off)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DeckTile("Render", ScydeIcons.Zap, Modifier.size(140.dp), TileState.Running)
                DeckTile("DaVinci Resolve", ScydeIcons.Scissors, Modifier.size(140.dp), TileState.Error)
                DeckTile("Not on this PC", ScydeIcons.Terminal, Modifier.size(140.dp), TileState.Disabled)
                DeckTile("Edit", ScydeIcons.Camera, Modifier.size(140.dp), TileState.Edit)
            }
        }
    }

    @Test
    fun deckTile_liveBadgeHold() = snap("DeckTile_live") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DeckTile("CPU temp", ScydeIcons.Thermometer, Modifier.size(140.dp), liveValue = "52°")
            DeckTile("Snap", ScydeIcons.Camera, Modifier.size(140.dp), badge = "3")
            DeckTile("Shutdown", ScydeIcons.Power, Modifier.size(140.dp), holdProgress = { 0.6f })
            DeckTile("A very long action name that wraps", ScydeIcons.Sparkles, Modifier.size(140.dp))
        }
    }

    @Test
    fun ringGauge_states() = snap("RingGauge_states") {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            RingGauge(34f, "CPU", temperatureC = 52f)
            RingGauge(81f, "GPU", temperatureC = 78f, state = GaugeState.Warn)
            RingGauge(100f, "GPU", temperatureC = 94f, state = GaugeState.Crit)
            RingGauge(0f, "CPU", state = GaugeState.Stale)
        }
    }

    @Test
    fun glassPanel_states() = snap("GlassPanel_states") {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            for (s in PanelState.entries) {
                GlassPanel(Modifier.width(240.dp).height(140.dp), state = s) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HudLabel("Panel")
                        ScydeText(s.name, style = ScydeTheme.type.title)
                        ScydeText("Body text on glass.", color = scydebox.core.designsystem.theme.ScydeColors.TextSecondary)
                    }
                }
            }
        }
    }

    @Test
    fun sparkline_states() = snap("Sparkline_states") {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            for (s in SparkState.entries) {
                GlassPanel(Modifier.width(420.dp).height(110.dp)) {
                    Column {
                        HudLabel("Net ↓ · ${s.name}")
                        Sparkline({ wave }, Modifier.width(388.dp).height(60.dp), state = s)
                    }
                }
            }
        }
    }

    @Test
    fun statusPill_and_typography() = snap("StatusPill_Type") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(PillStatus.Online, "Online")
                StatusPill(PillStatus.Warn, "Warn")
                StatusPill(PillStatus.Crit, "Crit")
                StatusPill(PillStatus.Offline, "Offline")
            }
            val t = ScydeTheme.type
            ScydeText("21:47", style = t.displayXL)
            ScydeText("61 %", style = t.display)
            ScydeText("Headline · Naslov pjesme čćđšž", style = t.headline)
            ScydeText("Title · Panel", style = t.title)
            ScydeText("Body · The quick brown fox jumps over the lazy dog.", style = t.body)
            HudLabel("label · cpu vram")
            ScydeText("micro · 12:04:33 · 3 ms", style = t.micro, color = scydebox.core.designsystem.theme.ScydeColors.TextTertiary)
        }
    }

    @Test
    fun statusStrip_states() = snap("StatusStrip_states") {
        Column(Modifier.width(845.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusStrip(StatusStripState("21:47", "DESK-PC", SwitcherState.Multiple, LinkStatus.Usb, 3, onAir = true, alarms = 1))
            StatusStrip(StatusStripState("21:47", "DESK-PC", SwitcherState.Single, LinkStatus.Connected, 9))
            StatusStrip(StatusStripState("21:47", "LAPTOP", SwitcherState.Switching, LinkStatus.Degraded, 240))
            StatusStrip(StatusStripState("21:47", null, SwitcherState.NoneOnline, LinkStatus.Offline, null))
        }
    }

    @Test
    fun railNav() = snap("RailNav") {
        RailNav(
            items = listOf(
                RailItem("home", "Home", ScydeIcons.Home),
                RailItem("deck", "Deck", ScydeIcons.Deck),
                RailItem("vitals", "Vitals", ScydeIcons.Vitals, badge = true),
                RailItem("media", "Media", ScydeIcons.Media),
                RailItem("display", "Display", ScydeIcons.Display),
            ),
            selectedKey = "deck",
            onSelect = {},
            modifier = Modifier.height(470.dp),
            bottom = listOf(RailItem("settings", "Settings", ScydeIcons.Settings, badge = true)),
        )
    }

    @Test
    fun accents() = AccentPreset.entries.forEach { preset ->
        snap("Accent_${preset.name}", ScydeSettings(accent = preset.color)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DeckTile("Mic", ScydeIcons.Mic, Modifier.size(140.dp), TileState.On)
                RingGauge(64f, "Load", size = 140.dp, numberStyle = ScydeTheme.type.headline)
                Sparkline({ wave }, Modifier.width(240.dp).height(80.dp))
            }
        }
    }

    @Test
    fun liteEffects() = snap("LiteEffects", ScydeSettings(liteEffects = true)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DeckTile("Mic", ScydeIcons.Mic, Modifier.size(140.dp), TileState.On)
            GlassPanel(Modifier.width(240.dp).height(140.dp), state = PanelState.Highlighted) { HudLabel("Lite effects") }
        }
    }
}
