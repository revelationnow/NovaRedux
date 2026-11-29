package com.novaredux.launcher.modes

import androidx.annotation.StringRes
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.calm.CalmMode
import com.novaredux.launcher.modes.eink.EinkMode
import java.time.LocalDateTime

// The modes as one layer over the user's settings (#26). LauncherPreferences
// lays it over the stored settings as they are read; nothing here writes
// them, so a mode turned off leaves NovaRedux as it was. Where two modes hold
// the same setting the later one wins: Calm mode decides what shows, and
// E-ink mode, which decides how things draw and move, comes last.
object ModeLayer {

    private val modes: List<Mode> = listOf(CalmMode, EinkMode)

    fun applied(prefs: LauncherPrefs): LauncherPrefs =
        on(prefs).fold(prefs) { held, mode ->
            mode.holds.fold(held) { next, hold -> if (hold.applies(next)) hold.set(next) else next }
        }

    // Why a Settings row can't change now: the reason of the mode that holds
    // it, or null while none does.
    @StringRes
    fun heldBy(prefs: LauncherPrefs, @StringRes row: Int): Int? =
        on(prefs).lastOrNull { mode -> mode.holds.any { row in it.rows && it.applies(prefs) } }?.reason

    // How NovaRedux's windows look: as the last mode on with a look of its
    // own has them, or as they always do (null).
    fun look(prefs: LauncherPrefs): WindowLook? = on(prefs).mapNotNull { it.look(prefs) }.lastOrNull()

    // The next time any mode turns on or off by itself, on or not now.
    fun nextChange(prefs: LauncherPrefs, now: LocalDateTime): LocalDateTime? =
        modes.mapNotNull { it.nextChange(prefs, now) }.minOrNull()

    private fun on(prefs: LauncherPrefs): List<Mode> = modes.filter { it.on(prefs) }
}
