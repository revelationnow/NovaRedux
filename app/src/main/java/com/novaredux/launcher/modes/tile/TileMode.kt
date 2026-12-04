package com.novaredux.launcher.modes.tile

import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.HomeSurface
import com.novaredux.launcher.modes.Hold
import com.novaredux.launcher.modes.Mode

// Tile mode (#41), after Windows Phone's Start: home a scrolling grid of
// flat tiles made from the home screen's items, with every app A-Z a swipe
// away (ui/tile/TileHome). It holds away what Start takes the place of
// (HomeSurface); the home pages stay as they are, hidden. With Minimal mode
// on too, Start shows.
object TileMode : Mode {

    override fun on(prefs: LauncherPrefs): Boolean = prefs.more.modeTile

    override val reason: Int = R.string.mode_held_by_tile

    override val holds: List<Hold> = HomeSurface.holds()
}
