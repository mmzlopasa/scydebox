package scydebox.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import scydebox.app.nav.Destination
import scydebox.app.showcase.ShowcaseFrame
import scydebox.app.showcase.ShowcaseScreen
import scydebox.core.designsystem.component.EmptyState
import scydebox.core.designsystem.component.LinkStatus
import scydebox.core.designsystem.component.RailItem
import scydebox.core.designsystem.component.RailNav
import scydebox.core.designsystem.component.StatusStrip
import scydebox.core.designsystem.component.StatusStripState
import scydebox.core.designsystem.component.SwitcherState
import scydebox.core.designsystem.theme.ScydeMotion
import scydebox.core.designsystem.theme.ScydeTheme
import scydebox.core.designsystem.util.AuroraBackground
import scydebox.core.diagnostics.DiagnosticsScreen
import scydebox.core.diagnostics.DiagnosticsSnapshot
import scydebox.core.diagnostics.TrackScreen

data class RootActions(
    val onSelect: (Destination) -> Unit = {},
    val onToggleLiteEffects: () -> Unit = {},
    val onToggleReduceMotion: () -> Unit = {},
    val onResetDiagnostics: () -> Unit = {},
)

/** App chrome: rail (72 dp) + status strip (32 dp) + the active screen. Stateless for screenshots. */
@Composable
fun ScydeboxRoot(
    destination: Destination,
    frame: State<ShowcaseFrame>,
    diagnostics: DiagnosticsSnapshot?,
    actions: RootActions,
    modifier: Modifier = Modifier,
) {
    val settings = ScydeTheme.settings
    AuroraBackground(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize()) {
            RailNav(
                items = Destination.main.map { RailItem(it.key, it.label, it.icon) },
                bottom = Destination.bottom.map { RailItem(it.key, it.label, it.icon) },
                selectedKey = destination.key,
                onSelect = { actions.onSelect(Destination.of(it)) },
            )
            Column(Modifier.fillMaxSize()) {
                StatusStrip(
                    StatusStripState(
                        clock = frame.value.clock,
                        pcName = "DEMO-PC",
                        switcher = SwitcherState.Single,
                        link = LinkStatus.Connected,
                        pingMs = frame.value.pingGatewayMs,
                    ),
                )
                val slide = with(LocalDensity.current) { ScydeMotion.EnterOffset.roundToPx() * 4 }
                val reduced = settings.reduceMotion
                // `page` token: shared axis X, 280 ms.
                AnimatedContent(
                    targetState = destination,
                    transitionSpec = {
                        val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (fadeIn(ScydeMotion.page(reduced)) + slideInHorizontally(ScydeMotion.page(reduced)) { dir * slide })
                            .togetherWith(fadeOut(ScydeMotion.page(reduced)) + slideOutHorizontally(ScydeMotion.page(reduced)) { -dir * slide })
                    },
                    label = "page",
                ) { dest ->
                    when (dest) {
                        Destination.Home -> ShowcaseScreen(frame)
                        Destination.Diagnostics -> DiagnosticsScreen(
                            snapshot = diagnostics,
                            liteEffects = settings.liteEffects,
                            reduceMotion = settings.reduceMotion,
                            onToggleLiteEffects = actions.onToggleLiteEffects,
                            onToggleReduceMotion = actions.onToggleReduceMotion,
                            onReset = actions.onResetDiagnostics,
                        )
                        else -> Placeholder(dest) { actions.onSelect(Destination.Home) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Placeholder(dest: Destination, onOpenHome: () -> Unit) {
    TrackScreen(dest.key)
    EmptyState(
        icon = dest.icon,
        message = "${dest.label} arrives in Phase ${dest.phase}. Home shows the design-system showcase.",
        modifier = Modifier.fillMaxSize(),
        actionLabel = "Open Home",
        actionIcon = Destination.Home.icon,
        onAction = onOpenHome,
    )
}
