package com.novaredux.launcher.ui.settings.modes

import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.settings.SettingItem

// Minimal mode's rows on the Modes page (#40): its switch, whether the list
// shows icons, and whether the clock shows over it. Its widgets are added on
// the home screen.
internal object MinimalModeRows {

    fun rows(viewModel: LauncherViewModel) = listOf(
        SettingItem.Toggle(
            R.string.mode_minimal,
            get = { it.more.modeMinimal },
            set = { viewModel.set(Pref.modeMinimal, it) },
            subtitle = R.string.mode_minimal_summary
        ),
        SettingItem.Toggle(
            R.string.mode_minimal_icons,
            get = { it.more.modeMinimalIcons },
            set = { viewModel.set(Pref.modeMinimalIcons, it) },
            subtitle = R.string.mode_minimal_icons_summary
        ).hiddenWhen(off).nested(),
        SettingItem.Toggle(
            R.string.mode_minimal_clock,
            get = { it.more.modeMinimalClock },
            set = { viewModel.set(Pref.modeMinimalClock, it) },
            subtitle = R.string.mode_minimal_clock_summary
        ).hiddenWhen(off).nested()
    )

    private val off: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
        SettingItem.HiddenBy(R.string.mode_minimal, SettingItem.HiddenBy.Needs.ON).takeIf { !prefs.more.modeMinimal }
    }
}
