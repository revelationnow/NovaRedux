package com.novaredux.launcher.ui.settings.modes

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.modes.calm.CalmPause
import com.novaredux.launcher.ui.LauncherViewModel

// The apps Calm mode pauses before (#30): a checklist by name. Apps not
// installed now keep their place in the list.
internal object CalmAppsDialog {

    fun show(context: Context, viewModel: LauncherViewModel) {
        val apps = viewModel.state.value.apps
            .distinctBy { CalmPause.key(it.userSerial, it.packageName) }
            .sortedBy { it.label.lowercase() }
        if (apps.isEmpty()) return
        val keys = apps.map { CalmPause.key(it.userSerial, it.packageName) }
        val chosen = viewModel.state.value.prefs.modeCalmPauseApps
        val checked = BooleanArray(apps.size) { keys[it] in chosen }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.mode_calm_pause_apps)
            .setMultiChoiceItems(apps.map { it.label }.toTypedArray(), checked) { _, which, on -> checked[which] = on }
            .setPositiveButton(R.string.save) { _, _ ->
                val listed = keys.toSet()
                val picked = keys.filterIndexed { index, _ -> checked[index] }
                viewModel.update(Pref.modeCalmPauseApps) { stored ->
                    stored.modeCalmPauseApps.filterNot { it in listed }.toSet() + picked
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // The row's line: none, or how many.
    fun summary(context: Context, prefs: LauncherPrefs): String {
        val count = prefs.modeCalmPauseApps.size
        return if (count == 0) {
            context.getString(R.string.option_none)
        } else {
            context.resources.getQuantityString(R.plurals.custom_icon_apps, count, count)
        }
    }
}
