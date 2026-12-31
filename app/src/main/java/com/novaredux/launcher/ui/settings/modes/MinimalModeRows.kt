package com.novaredux.launcher.ui.settings.modes

import android.content.Context
import com.novaredux.launcher.R
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.settings.SettingItem

// Minimal mode's rows on the Modes page (#40): its switch, and while it is
// on, the way to its own page (MinimalPage).
internal object MinimalModeRows {

    fun rows(context: Context, viewModel: LauncherViewModel, openSection: (Int) -> Unit) = listOf(
        SettingItem.Toggle(
            R.string.mode_minimal,
            get = { it.more.modeMinimal },
            set = { viewModel.set(Pref.modeMinimal, it) },
            subtitle = R.string.mode_minimal_summary
        ),
        SettingItem.Row(
            R.string.mode_minimal_customize,
            subtitle = { context.getString(R.string.mode_minimal_customize_summary) },
            onClick = { openSection(R.string.mode_minimal_customize) }
        ).hiddenWhen { prefs ->
            SettingItem.HiddenBy(R.string.mode_minimal, SettingItem.HiddenBy.Needs.ON)
                .takeIf { !prefs.more.modeMinimal }
        }.describedBy(R.string.mode_minimal_customize_summary).nested()
    )
}
