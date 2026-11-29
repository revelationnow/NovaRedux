package com.novaredux.launcher.ui.settings.modes

import android.content.Context
import androidx.annotation.StringRes
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LaunchableApp
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.data.PrefSpec
import com.novaredux.launcher.modes.calm.CalmPause
import com.novaredux.launcher.ui.LauncherViewModel

// Calm mode's lists of apps, each a checklist by name: the apps a pause
// comes before (#30), and the apps that show while only chosen ones do
// (#34). Apps not installed now keep their place in a list.
internal object CalmAppsDialog {

    private class AppList(
        @StringRes val title: Int,
        val pref: PrefSpec<Set<String>>,
        val read: (LauncherPrefs) -> Set<String>,
        // How the list holds an app.
        val key: (LaunchableApp) -> String
    )

    // By app: "userSerial/package".
    private val PAUSED = AppList(R.string.mode_calm_pause_apps, Pref.modeCalmPauseApps, { it.modeCalmPauseApps }) {
        CalmPause.key(it.userSerial, it.packageName)
    }

    // By drawer entry, as Hidden apps holds them: "userSerial/package/class".
    private val CHOSEN = AppList(R.string.mode_calm_chosen_apps, Pref.modeCalmChosenApps, { it.modeCalmChosenApps }) {
        "${it.userSerial}/${it.packageName}/${it.className}"
    }

    fun showPaused(context: Context, viewModel: LauncherViewModel) = show(context, viewModel, PAUSED)

    fun showChosen(context: Context, viewModel: LauncherViewModel) = show(context, viewModel, CHOSEN)

    fun pausedSummary(context: Context, prefs: LauncherPrefs): String = summary(context, PAUSED.read(prefs).size)

    fun chosenSummary(context: Context, prefs: LauncherPrefs): String = summary(context, CHOSEN.read(prefs).size)

    private fun show(context: Context, viewModel: LauncherViewModel, list: AppList) {
        val apps = viewModel.state.value.apps.distinctBy(list.key).sortedBy { it.label.lowercase() }
        if (apps.isEmpty()) return
        val keys = apps.map(list.key)
        val chosen = list.read(viewModel.state.value.prefs)
        val checked = BooleanArray(apps.size) { keys[it] in chosen }
        MaterialAlertDialogBuilder(context)
            .setTitle(list.title)
            .setMultiChoiceItems(apps.map { it.label }.toTypedArray(), checked) { _, which, on -> checked[which] = on }
            .setPositiveButton(R.string.save) { _, _ ->
                val listed = keys.toSet()
                val picked = keys.filterIndexed { index, _ -> checked[index] }
                viewModel.update(list.pref) { stored -> list.read(stored).filterNot { it in listed }.toSet() + picked }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // A row's line: none, or how many.
    private fun summary(context: Context, count: Int): String =
        if (count == 0) {
            context.getString(R.string.option_none)
        } else {
            context.resources.getQuantityString(R.plurals.custom_icon_apps, count, count)
        }
}
