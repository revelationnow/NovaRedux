package com.novaredux.launcher.ui.settings.modes

import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.settings.SettingItem

// Tile mode's rows on the Modes page (#41): its switch, and while it is on,
// the tiles' colours and live tiles. A tile's size is set on the tile.
internal object TileModeRows {

    fun rows(viewModel: LauncherViewModel) = listOf(
        SettingItem.Toggle(
            R.string.mode_tile,
            get = { it.more.modeTile },
            set = { viewModel.set(Pref.modeTile, it) },
            subtitle = R.string.mode_tile_summary
        ),
        SettingItem.Toggle(
            R.string.mode_tile_app_colors,
            get = { it.more.modeTileAppColors },
            set = { viewModel.set(Pref.modeTileAppColors, it) },
            subtitle = R.string.mode_tile_app_colors_summary
        ).hiddenWhen(off).nested(),
        SettingItem.Toggle(
            R.string.mode_tile_live,
            get = { it.more.modeTileLive },
            set = { viewModel.set(Pref.modeTileLive, it) },
            subtitle = R.string.mode_tile_live_summary
        ).hiddenWhen(off).nested()
    )

    private val off: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
        SettingItem.HiddenBy(R.string.mode_tile, SettingItem.HiddenBy.Needs.ON).takeIf { !prefs.more.modeTile }
    }
}
