package com.novaredux.launcher.modes.minimal

import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.HomeSurface
import com.novaredux.launcher.modes.Hold
import com.novaredux.launcher.modes.Mode
import com.novaredux.launcher.modes.tile.TileMode

// Minimal mode (#40), after Niagara Launcher: no app drawer, home the
// favorites and a list of every app A-Z under a clock and widgets
// (ui/minimal/MinimalHome). It
// holds away what the list takes the place of (HomeSurface). The home pages
// stay as they are, hidden, and come back when it goes off.
object MinimalMode : Mode {

    override fun on(prefs: LauncherPrefs): Boolean = prefs.more.modeMinimal

    // Its home is up: Tile mode's Start shows instead while both are on.
    fun shows(prefs: LauncherPrefs): Boolean = on(prefs) && !TileMode.on(prefs)

    override val reason: Int = R.string.mode_held_by_minimal

    override val holds: List<Hold> = HomeSurface.holds()
}
