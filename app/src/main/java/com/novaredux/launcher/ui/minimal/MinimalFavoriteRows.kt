package com.novaredux.launcher.ui.minimal

import android.content.Context
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LaunchableApp
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.modes.minimal.MinimalFavorites
import com.novaredux.launcher.modes.minimal.MinimalMode
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.NovaReduxPopupMenu

// An app's menu while Minimal mode's home shows (#40): in or out of the
// favorites, and one of them up or down among those that show.
internal object MinimalFavoriteRows {

    fun add(menu: NovaReduxPopupMenu, context: Context, viewModel: LauncherViewModel, app: LaunchableApp) {
        val prefs = viewModel.state.value.prefs
        if (!MinimalMode.shows(prefs) || app.privateSpace) return
        val key = MinimalFavorites.key(app)
        val favorite = key in MinimalFavorites.parse(prefs.more.modeMinimalFavorites)
        val title = if (favorite) R.string.minimal_favorite_remove else R.string.minimal_favorite_add
        val icon = if (favorite) R.drawable.ic_menu_remove_item else R.drawable.ic_menu_favorite
        menu.addRow(context.getString(title), icon) {
            viewModel.update(Pref.modeMinimalFavorites) { MinimalFavorites.toggled(it.more.modeMinimalFavorites, key) }
        }
        if (!favorite) return
        val showing = MinimalFavorites.among(prefs.more.modeMinimalFavorites, viewModel.visibleApps())
            .map(MinimalFavorites::key)
        val move = { by: Int ->
            viewModel.update(Pref.modeMinimalFavorites) {
                MinimalFavorites.moved(it.more.modeMinimalFavorites, key, by, showing)
            }
            Unit
        }
        if (key != showing.firstOrNull()) {
            menu.addRow(context.getString(R.string.move_up), R.drawable.ic_menu_move_up) { move(-1) }
        }
        if (key != showing.lastOrNull()) {
            menu.addRow(context.getString(R.string.move_down), R.drawable.ic_menu_move_down) { move(1) }
        }
    }
}
