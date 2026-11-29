package com.novaredux.launcher.ui.settings.modes

import android.content.Context
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.modes.calm.CalmMode
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.settings.SettingItem
import com.novaredux.launcher.ui.settings.SettingsSection

// The Modes page (#26): each mode's switch, with its options under it. A
// mode lays its values over the user's own settings and gives them back
// when it goes off (modes/ModeLayer); the rows it holds elsewhere in
// Settings say so.
internal object ModesSection {

    fun section(context: Context, viewModel: LauncherViewModel): SettingsSection = SettingsSection(
        R.string.settings_section_modes,
        calm(context, viewModel) + listOf(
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

    // Calm mode (#29): its switch, on by hand or by its schedules, with its
    // options always there, so a schedule can be set while it is off.
    private fun calm(context: Context, viewModel: LauncherViewModel): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.mode_calm,
            get = { CalmMode.on(it) },
            set = { on -> viewModel.setAll(CalmMode.turn(on, viewModel.state.value.prefs)) },
            subtitleText = { prefs ->
                val scheduled = !prefs.modeCalm && CalmMode.byScheduleNow(prefs)
                context.getString(if (scheduled) R.string.mode_calm_by_schedule else R.string.mode_calm_summary)
            }
        ),
        SettingItem.Row(
            R.string.mode_calm_schedules,
            subtitle = { CalmSchedulesDialog.summary(context, it) },
            onClick = { CalmSchedulesDialog.show(context, viewModel) }
        ).nested(),
        SettingItem.Toggle(
            R.string.mode_calm_grey,
            get = { it.modeCalmGrey },
            set = { viewModel.set(Pref.modeCalmGrey, it) },
            subtitle = R.string.mode_calm_grey_summary
        ).nested(),
        SettingItem.Toggle(
            R.string.mode_calm_names_only,
            get = { it.modeCalmNamesOnly },
            set = { viewModel.set(Pref.modeCalmNamesOnly, it) },
            subtitle = R.string.mode_calm_names_only_summary
        ).nested()
    )

    // E-ink mode's options show while it is on.
    private val einkOff: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
        SettingItem.HiddenBy(R.string.mode_eink, SettingItem.HiddenBy.Needs.ON).takeIf { !prefs.modeEink }
    }
}
