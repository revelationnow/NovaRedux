package com.novaredux.launcher.modes

import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import com.novaredux.launcher.data.LauncherPrefs
import java.time.LocalDateTime

// One mode (#26): whether it is on, the settings it holds while it is, each
// by the Settings row that shows it, and how it paints NovaRedux's windows.
interface Mode {

    fun on(prefs: LauncherPrefs): Boolean

    // The line a held row shows in place of its own: "Set by E-ink mode".
    @get:StringRes
    val reason: Int

    val holds: List<Hold>

    fun look(prefs: LauncherPrefs): WindowLook? = null

    // The next time after `now` it turns on or off by itself (a schedule),
    // or null if it never does.
    fun nextChange(prefs: LauncherPrefs, now: LocalDateTime): LocalDateTime? = null
}

// A setting a mode holds: the Settings rows that show it, by their titles,
// whether it holds it under these settings (one of its own options), and
// what the mode puts in its place.
class Hold(
    @StringRes vararg val rows: Int,
    val applies: (LauncherPrefs) -> Boolean = { true },
    val set: (LauncherPrefs) -> LauncherPrefs
)

// How a mode paints NovaRedux's windows: a plain colour in place of the
// wallpaper (null keeps the wallpaper), a filter over all they draw, and the
// colour of what is drawn straight over the home screen's background (the
// labels, the page indicator, the glance widget), null keeping their own.
data class WindowLook(
    @ColorInt val background: Int? = null,
    val filter: WindowFilter? = null,
    @ColorInt val onHome: Int? = null
)

enum class WindowFilter {
    // Grey: colour taken out.
    GREY,

    // Ink: grey, with the contrast raised for e-paper.
    INK,

    // Color blind mode's corrections (#39): red-green, green-red and
    // blue-yellow.
    DEUTAN,
    PROTAN,
    TRITAN
}
