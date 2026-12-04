package com.novaredux.launcher.ui.settings.modes

import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.settings.SettingItem

// Elderly mode's rows on the Modes page (#38): its switch, and its options
// while it is on.
internal object ElderlyModeRows {

    fun rows(viewModel: LauncherViewModel) = listOf(
        SettingItem.Toggle(
            R.string.mode_elderly,
            get = { it.more.modeElderly },
            set = { viewModel.set(Pref.modeElderly, it) },
            subtitle = R.string.mode_elderly_summary
        ),
        SettingItem.Toggle(
            R.string.mode_elderly_dark,
            get = { it.more.modeElderlyDark },
            set = { viewModel.set(Pref.modeElderlyDark, it) },
            subtitle = R.string.mode_elderly_dark_summary
        ).hiddenWhen(off).nested(),
        SettingItem.Toggle(
            R.string.mode_elderly_wallpaper,
            get = { it.more.modeElderlyWallpaper },
            set = { viewModel.set(Pref.modeElderlyWallpaper, it) },
            subtitle = R.string.mode_elderly_wallpaper_summary
        ).hiddenWhen(off).nested(),
        SettingItem.Toggle(
            R.string.mode_elderly_lock,
            get = { it.more.modeElderlyLock },
            set = { viewModel.set(Pref.modeElderlyLock, it) },
            subtitle = R.string.mode_elderly_lock_summary
        ).hiddenWhen(off).nested()
    )

    private val off: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
        SettingItem.HiddenBy(R.string.mode_elderly, SettingItem.HiddenBy.Needs.ON).takeIf { !prefs.more.modeElderly }
    }
}
