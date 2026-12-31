package com.novaredux.launcher.ui.settings.modes

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.modes.minimal.MinimalFavorites
import com.novaredux.launcher.ui.LauncherViewModel

// Minimal mode's favorites (#40) as a checklist of apps by name. Their order
// is set on the home screen, from each one's menu.
internal object MinimalFavoritesDialog {

    fun show(context: Context, viewModel: LauncherViewModel) {
        val apps = viewModel.state.value.apps.filterNot { it.privateSpace }.sortedBy { it.label.lowercase() }
        if (apps.isEmpty()) return
        val keys = apps.map(MinimalFavorites::key)
        val now = MinimalFavorites.parse(viewModel.state.value.prefs.more.modeMinimalFavorites)
        val checked = BooleanArray(apps.size) { keys[it] in now }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.minimal_favorites)
            .setMultiChoiceItems(apps.map { it.label }.toTypedArray(), checked) { _, which, on -> checked[which] = on }
            .setPositiveButton(R.string.save) { _, _ ->
                val picked = keys.filterIndexed { index, _ -> checked[index] }.toSet()
                viewModel.update(Pref.modeMinimalFavorites) {
                    MinimalFavorites.chosen(it.more.modeMinimalFavorites, keys, picked)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    fun summary(context: Context, prefs: LauncherPrefs): String {
        val count = MinimalFavorites.parse(prefs.more.modeMinimalFavorites).size
        return if (count == 0) {
            context.getString(R.string.minimal_favorites_none)
        } else {
            context.resources.getQuantityString(R.plurals.custom_icon_apps, count, count)
        }
    }
}
