package com.novaredux.launcher.ui.settings.modes

import android.content.Context
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.modes.ColorCorrection
import com.novaredux.launcher.modes.colorblind.ColorBlindMode
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.settings.Choice
import com.novaredux.launcher.ui.settings.SettingItem

// Color blind mode's rows on the Modes page (#39): its switch, and the
// filter while it is on.
internal object ColorBlindModeRows {

    fun rows(context: Context, viewModel: LauncherViewModel, pickChoice: (Choice) -> Unit) = listOf(
        SettingItem.Toggle(
            R.string.mode_color_blind,
            get = { it.more.modeColorBlind },
            set = { viewModel.set(Pref.modeColorBlind, it) },
            subtitle = R.string.mode_color_blind_summary
        ),
        SettingItem.Row(
            R.string.mode_color_blind_filter,
            subtitle = { context.getString(label(it.more.modeColorBlindFilter)) },
            onClick = {
                val filters = ColorBlindMode.FILTERS
                val now = viewModel.state.value.prefs.more.modeColorBlindFilter
                pickChoice(
                    Choice(
                        R.string.mode_color_blind_filter,
                        filters.map { context.getString(label(it)) },
                        filters.indexOf(now).coerceAtLeast(0),
                        { viewModel.set(Pref.modeColorBlindFilter, filters[it]) }
                    )
                )
            }
        ).hiddenWhen(off).nested()
    )

    private fun label(filter: Int): Int = when (filter) {
        ColorCorrection.PROTANOMALY -> R.string.mode_color_blind_protan
        ColorCorrection.TRITANOMALY -> R.string.mode_color_blind_tritan
        else -> R.string.mode_color_blind_deutan
    }

    private val off: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
        SettingItem.HiddenBy(R.string.mode_color_blind, SettingItem.HiddenBy.Needs.ON)
            .takeIf { !prefs.more.modeColorBlind }
    }
}
