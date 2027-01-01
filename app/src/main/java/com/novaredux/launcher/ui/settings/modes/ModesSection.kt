package com.novaredux.launcher.ui.settings.modes

import android.content.Context
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.modes.ColorCorrection
import com.novaredux.launcher.modes.calm.CalmGreyscale
import com.novaredux.launcher.modes.calm.CalmMode
import com.novaredux.launcher.modes.calm.CalmOffWait
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.settings.Choice
import com.novaredux.launcher.ui.settings.SettingItem
import com.novaredux.launcher.ui.settings.SettingsSection

// The Modes page (#26): each mode's switch, with its options under it. A
// mode lays its values over the user's own settings and gives them back
// when it goes off (modes/ModeLayer); the rows it holds elsewhere in
// Settings say so.
internal object ModesSection {

    // showStored: the switches show what is stored again.
    fun section(
        context: Context,
        viewModel: LauncherViewModel,
        pickChoice: (Choice) -> Unit,
        openSection: (Int) -> Unit,
        showStored: () -> Unit
    ): SettingsSection =
        SettingsSection(
            R.string.settings_section_modes,
            calm(context, viewModel, showStored) + grey(context, viewModel) + chosen(context, viewModel) +
                pause(context, viewModel) + eink(viewModel) + einkPages(viewModel) + EasyModeRows.rows(viewModel) +
                ColorBlindModeRows.rows(context, viewModel, pickChoice) +
                MinimalModeRows.rows(context, viewModel, openSection) +
                TileModeRows.rows(viewModel) + advanced(context, viewModel)
        )

    // Calm mode (#29): its switch, on by hand or by its schedules, with its
    // options always there, so a schedule can be set while it is off.
    private fun calm(context: Context, viewModel: LauncherViewModel, showStored: () -> Unit) = listOf(
        SettingItem.Toggle(
            R.string.mode_calm,
            get = { CalmMode.on(it) },
            set = { on -> turnCalm(context, viewModel, on, showStored) },
            // The settings here are those in effect, which say calm is on
            // during a scheduled stretch (CalmMode's holds).
            subtitleText = { prefs ->
                val scheduled = CalmMode.byScheduleNow(prefs)
                context.getString(if (scheduled) R.string.mode_calm_by_schedule else R.string.mode_calm_summary)
            }
        ),
        SettingItem.Row(
            R.string.mode_calm_schedules,
            subtitle = { CalmSchedulesDialog.summary(context, it) },
            onClick = { CalmSchedulesDialog.show(context, viewModel) }
        ).nested()
    )

    // Grey screen, with the whole phone in Android's own greyscale where it
    // can be (#36): its line says which way, and a row under it leads to
    // Do Not Disturb access while it hasn't got it. Color correction is the
    // power users' way, under Advanced (#37).
    private fun grey(context: Context, viewModel: LauncherViewModel) = listOf(
        SettingItem.Toggle(
            R.string.mode_calm_grey,
            get = { it.modeCalmGrey },
            set = { viewModel.set(Pref.modeCalmGrey, it) },
            subtitle = R.string.mode_calm_grey_summary,
            subtitleText = { prefs ->
                val line = when (CalmGreyscale.way(context, prefs)) {
                    CalmGreyscale.Way.COLOR_CORRECTION -> R.string.mode_calm_grey_color_on
                    CalmGreyscale.Way.ANDROID_MODE -> R.string.mode_calm_grey_whole
                    CalmGreyscale.Way.NONE -> R.string.mode_calm_grey_summary
                }
                context.getString(line)
            }
        ).nested(),
        SettingItem.Row(
            R.string.mode_calm_grey_access,
            subtitle = { context.getString(R.string.mode_calm_grey_access_summary) },
            onClick = { CalmGreyscale.openAccess(context) },
            visibleIf = {
                it.modeCalmGrey && CalmGreyscale.supported() &&
                    CalmGreyscale.way(context, it) == CalmGreyscale.Way.NONE
            }
        ).nested(2)
    )

    // Advanced, for power users (#37): the modes may change Android's own
    // color correction, so the whole phone follows, once a permission is
    // granted over adb. The command shows, copied with a tap, until it is.
    private fun advanced(context: Context, viewModel: LauncherViewModel) = listOf(
        SettingItem.Accordion(R.string.advanced),
        SettingItem.Toggle(
            R.string.mode_system_color,
            get = { it.more.modeSystemColor },
            set = { viewModel.set(Pref.modeSystemColor, it) },
            subtitle = R.string.mode_system_color_summary
        ),
        SettingItem.Row(
            R.string.mode_calm_grey_color,
            subtitle = {
                context.getString(R.string.mode_calm_grey_color_summary, ColorCorrection.grantCommand(context))
            },
            onClick = { ColorCorrection.copyGrantCommand(context) },
            visibleIf = { it.more.modeSystemColor && !ColorCorrection.allowed(context) }
        ).nested()
    )

    // What Calm mode leaves showing: names only, chosen apps only.
    private fun chosen(context: Context, viewModel: LauncherViewModel) = listOf(
        SettingItem.Toggle(
            R.string.mode_calm_names_only,
            get = { it.modeCalmNamesOnly },
            set = { viewModel.set(Pref.modeCalmNamesOnly, it) },
            subtitle = R.string.mode_calm_names_only_summary
        ).nested(),
        SettingItem.Toggle(
            R.string.mode_calm_only_chosen,
            get = { it.modeCalmOnlyChosen },
            set = { viewModel.set(Pref.modeCalmOnlyChosen, it) },
            subtitle = R.string.mode_calm_only_chosen_summary
        ).nested(),
        SettingItem.Row(
            R.string.mode_calm_chosen_apps,
            subtitle = { CalmAppsDialog.chosenSummary(context, it) },
            onClick = { CalmAppsDialog.showChosen(context, viewModel) }
        ).nested()
    )

    // Calm mode's pause before distracting apps (#30), its notifications and
    // its wait to turn off.
    private fun pause(context: Context, viewModel: LauncherViewModel) = listOf(
        SettingItem.Row(
            R.string.mode_calm_pause_apps,
            subtitle = { CalmAppsDialog.pausedSummary(context, it) },
            onClick = { CalmAppsDialog.showPaused(context, viewModel) }
        ).nested(),
        SettingItem.Slider(
            R.string.mode_calm_pause_seconds, min = Pref.CALM_PAUSE_MIN, max = Pref.CALM_PAUSE_MAX, step = 1,
            get = { it.modeCalmPauseSeconds },
            set = { viewModel.set(Pref.modeCalmPauseSeconds, it) },
            display = { context.resources.getQuantityString(R.plurals.mode_calm_pause_seconds_value, it, it) }
        ).nested(),
        SettingItem.Toggle(
            R.string.mode_calm_hold_notifications,
            get = { it.modeCalmHoldNotifications },
            set = { viewModel.set(Pref.modeCalmHoldNotifications, it) },
            subtitle = R.string.mode_calm_hold_notifications_summary
        ).nested(),
        SettingItem.Toggle(
            R.string.mode_calm_off_wait,
            get = { it.modeCalmOffWait },
            set = { viewModel.set(Pref.modeCalmOffWait, it) },
            subtitle = R.string.mode_calm_off_wait_summary
        ).nested()
    )

    // On at once; off after the wait, where it is chosen (#30), the switch
    // showing it on until then.
    private fun turnCalm(context: Context, viewModel: LauncherViewModel, on: Boolean, showStored: () -> Unit) {
        val prefs = viewModel.state.value.prefs
        if (!on && CalmOffWait.wanted(prefs)) {
            showStored()
            CalmOffWait.ask(context) { viewModel.setAll(CalmMode.turn(false, viewModel.state.value.prefs)) }.show()
        } else {
            viewModel.setAll(CalmMode.turn(on, prefs))
        }
    }

    // E-ink mode (#27): its look and motion, showing while it is on.
    private fun eink(viewModel: LauncherViewModel) = listOf(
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
            R.string.mode_eink_color,
            get = { it.more.modeEinkColor },
            set = { viewModel.set(Pref.modeEinkColor, it) },
            subtitle = R.string.mode_eink_color_summary
        ).hiddenWhen(einkOff).nested(),
        SettingItem.Toggle(
            R.string.mode_eink_wallpaper,
            get = { it.modeEinkWallpaper },
            set = { viewModel.set(Pref.modeEinkWallpaper, it) },
            subtitle = R.string.mode_eink_wallpaper_summary
        ).hiddenWhen(einkOff).nested(),
        SettingItem.Toggle(
            R.string.mode_eink_animations,
            get = { it.more.modeEinkAnimations },
            set = { viewModel.set(Pref.modeEinkAnimations, it) },
            subtitle = R.string.mode_eink_animations_summary
        ).hiddenWhen(einkOff).nested()
    )

    // E-ink mode's refresh and how its pages turn.
    private fun einkPages(viewModel: LauncherViewModel) = listOf(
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
        ).hiddenWhen(einkOff).nested(),
        SettingItem.Toggle(
            R.string.mode_eink_scroll_drawer,
            get = { it.modeEinkScrollDrawer },
            set = { viewModel.set(Pref.modeEinkScrollDrawer, it) },
            subtitle = R.string.mode_eink_scroll_drawer_summary
        ).hiddenWhen(einkOff).nested()
    )

    private val einkOff: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
        SettingItem.HiddenBy(R.string.mode_eink, SettingItem.HiddenBy.Needs.ON).takeIf { !prefs.modeEink }
    }
}
