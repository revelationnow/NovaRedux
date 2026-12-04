package com.novaredux.launcher.modes.minimal

import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.Hold
import com.novaredux.launcher.modes.Mode
import com.novaredux.launcher.ui.IndicatorStyle
import com.novaredux.launcher.ui.SearchBarConfig

// Minimal mode (#40), after Niagara Launcher: no app drawer, home a list of
// every app A-Z under a small area of widgets (ui/minimal/MinimalHome). It
// holds away what the list takes the place of: the dock, the home search
// bar, the page dots and the feed page. The home pages stay as they are,
// hidden, and come back when it goes off.
object MinimalMode : Mode {

    override fun on(prefs: LauncherPrefs): Boolean = prefs.more.modeMinimal

    override val reason: Int = R.string.mode_held_by_minimal

    override val holds: List<Hold> = listOf(
        Hold(R.string.dock_enabled) { it.copy(dockEnabled = false) },
        Hold(R.string.search_bar_placement) { it.copy(searchBarConfig = noHomeBar(it.searchBarConfig)) },
        Hold(R.string.page_indicator) { it.copy(pageIndicatorStyle = IndicatorStyle.NONE) },
        Hold(R.string.feed_enabled) { it.copy(feedEnabled = false) }
    )

    private fun noHomeBar(raw: String): String {
        val bars = SearchBarConfig.decode(raw)
        return bars.copy(desktop = bars.desktop.copy(placement = NO_BAR)).encode()
    }

    private const val NO_BAR = "NONE"
}
