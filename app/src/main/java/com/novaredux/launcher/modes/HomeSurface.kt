package com.novaredux.launcher.modes

import com.novaredux.launcher.R
import com.novaredux.launcher.ui.IndicatorStyle
import com.novaredux.launcher.ui.SearchBarConfig

// What a mode with a home of its own (Minimal mode's list, #40; Tile mode's
// Start, #41) holds away while it shows over the home pages: the dock, the
// home search bar, the page dots and the feed page.
object HomeSurface {

    fun holds(): List<Hold> = listOf(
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
