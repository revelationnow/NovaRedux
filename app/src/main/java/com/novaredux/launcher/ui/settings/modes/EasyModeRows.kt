package com.novaredux.launcher.ui.settings.modes

import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.settings.SettingItem

// Easy mode's rows on the Modes page (#38): its switch, and its options
// while it is on.
internal object EasyModeRows {

    fun rows(viewModel: LauncherViewModel) = listOf(
        SettingItem.Toggle(
            R.string.mode_easy,
            get = { it.more.modeEasy },
            set = { viewModel.set(Pref.modeEasy, it) },
            subtitle = R.string.mode_easy_summary
        ),
        SettingItem.Toggle(
            R.string.mode_easy_dark,
            get = { it.more.modeEasyDark },
            set = { viewModel.set(Pref.modeEasyDark, it) },
            subtitle = R.string.mode_easy_dark_summary
        ).hiddenWhen(off).nested(),
        SettingItem.Toggle(
            R.string.mode_easy_wallpaper,
            get = { it.more.modeEasyWallpaper },
            set = { viewModel.set(Pref.modeEasyWallpaper, it) },
            subtitle = R.string.mode_easy_wallpaper_summary
        ).hiddenWhen(off).nested(),
        SettingItem.Toggle(
            R.string.mode_easy_lock,
            get = { it.more.modeEasyLock },
            set = { viewModel.set(Pref.modeEasyLock, it) },
            subtitle = R.string.mode_easy_lock_summary
        ).hiddenWhen(off).nested()
    )

    private val off: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
        SettingItem.HiddenBy(R.string.mode_easy, SettingItem.HiddenBy.Needs.ON).takeIf { !prefs.more.modeEasy }
    }
}
