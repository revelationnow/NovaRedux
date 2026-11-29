package com.novaredux.launcher.ui.settings.modes

import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.settings.SettingItem
import com.novaredux.launcher.ui.settings.SettingsSection

// The Modes page (#26): each mode's switch, with its options under it while
// it is on. A mode lays its values over the user's own settings and gives
// them back when it goes off (modes/ModeLayer); the rows it holds elsewhere
// in Settings say so.
internal object ModesSection {

    fun section(viewModel: LauncherViewModel): SettingsSection = SettingsSection(
        R.string.settings_section_modes,
        listOf(
            SettingItem.Toggle(
                R.string.mode_eink,
                get = { it.modeEink },
                set = { viewModel.set(Pref.modeEink, it) },
                subtitle = R.string.mode_eink_summary
            ),
            SettingItem.Toggle(
                R.string.mode_eink_dark,
                get = { it.modeEinkDark },
                set = { viewModel.set(Pref.modeEinkDark, it) },
                subtitle = R.string.mode_eink_dark_summary
            ).hiddenWhen(einkOff).nested(),
            SettingItem.Toggle(
                R.string.mode_eink_wallpaper,
                get = { it.modeEinkWallpaper },
                set = { viewModel.set(Pref.modeEinkWallpaper, it) },
                subtitle = R.string.mode_eink_wallpaper_summary
            ).hiddenWhen(einkOff).nested(),
            SettingItem.Toggle(
                R.string.mode_eink_refresh_home,
                get = { it.modeEinkRefreshHome },
                set = { viewModel.set(Pref.modeEinkRefreshHome, it) },
                subtitle = R.string.mode_eink_refresh_home_summary
            ).hiddenWhen(einkOff).nested(),
            SettingItem.Toggle(
                R.string.mode_eink_refresh_close,
                get = { it.modeEinkRefreshClose },
                set = { viewModel.set(Pref.modeEinkRefreshClose, it) },
                subtitle = R.string.mode_eink_refresh_close_summary
            ).hiddenWhen(einkOff).nested(),
            SettingItem.Toggle(
                R.string.mode_eink_page_keys,
                get = { it.modeEinkPageKeys },
                set = { viewModel.set(Pref.modeEinkPageKeys, it) },
                subtitle = R.string.mode_eink_page_keys_summary
            ).hiddenWhen(einkOff).nested()
        )
    )

    // E-ink mode's options show while it is on.
    private val einkOff: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
        SettingItem.HiddenBy(R.string.mode_eink, SettingItem.HiddenBy.Needs.ON).takeIf { !prefs.modeEink }
    }
}
