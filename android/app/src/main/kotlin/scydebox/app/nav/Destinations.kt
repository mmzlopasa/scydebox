package scydebox.app.nav

import androidx.compose.ui.graphics.vector.ImageVector
import scydebox.core.designsystem.icon.ScydeIcons

/** Rail destinations (DESIGN.md §9). Phase 0: Home shows the Showcase, the rest are placeholders. */
enum class Destination(val key: String, val label: String, val icon: ImageVector, val phase: Int) {
    Home("home", "Home", ScydeIcons.Home, 0),
    Deck("deck", "Deck", ScydeIcons.Deck, 3),
    Vitals("vitals", "Vitals", ScydeIcons.Vitals, 2),
    Media("media", "Media", ScydeIcons.Media, 4),
    Display("display", "Display", ScydeIcons.Display, 6),
    Diagnostics("diagnostics", "Diagnostics", ScydeIcons.Diagnostics, 0),
    Settings("settings", "Settings", ScydeIcons.Settings, 1),
    ;

    companion object {
        val main = listOf(Home, Deck, Vitals, Media, Display)
        val bottom = listOf(Diagnostics, Settings)
        fun of(key: String) = entries.first { it.key == key }
    }
}
