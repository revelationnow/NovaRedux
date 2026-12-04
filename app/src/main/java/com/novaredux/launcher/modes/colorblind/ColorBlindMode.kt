package com.novaredux.launcher.modes.colorblind

import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.ColorCorrection
import com.novaredux.launcher.modes.Hold
import com.novaredux.launcher.modes.Mode
import com.novaredux.launcher.modes.WindowFilter
import com.novaredux.launcher.modes.WindowLook

// Color blind mode (#39): a correction filter over everything NovaRedux
// draws, for red-green, green-red or blue-yellow color blindness, the three
// filters Android's own color correction has. It holds no setting. On the
// whole phone too, for power users, through ColorCorrection. Grey (Calm
// mode's Grey screen, E-ink mode) goes over it: it comes first in the layer.
object ColorBlindMode : Mode {

    override fun on(prefs: LauncherPrefs): Boolean = prefs.more.modeColorBlind

    override val reason: Int = R.string.mode_color_blind

    override val holds: List<Hold> = emptyList()

    override fun look(prefs: LauncherPrefs): WindowLook = WindowLook(filter = filter(prefs.more.modeColorBlindFilter))

    // Android's filter numbers, in the order its settings list them.
    val FILTERS = listOf(ColorCorrection.DEUTERANOMALY, ColorCorrection.PROTANOMALY, ColorCorrection.TRITANOMALY)

    fun filter(android: Int): WindowFilter = when (android) {
        ColorCorrection.PROTANOMALY -> WindowFilter.PROTAN
        ColorCorrection.TRITANOMALY -> WindowFilter.TRITAN
        else -> WindowFilter.DEUTAN
    }
}
