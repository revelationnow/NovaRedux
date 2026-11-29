package com.novaredux.launcher.modes.calm

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AlertDialog
import androidx.core.content.edit
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import java.time.LocalDate

// Calm mode's pause (#30): opening an app marked as distracting, from
// NovaRedux, waits on a few seconds with its name and how often it was
// opened today, then Open or Not now. A pause turns a reflex into a choice
// without locking anyone out. Opened, the same app goes without a pause for
// a few minutes. Only opens through NovaRedux pause; the counts stay on the
// phone, in a file of their own, never in a backup.
object CalmPause {

    private const val GRACE_MS = 5 * 60_000L
    private const val SECOND_MS = 1_000L
    private const val FILE = "calm_opens"

    // When each app was last opened through a pause, this run.
    private val opened = mutableMapOf<String, Long>()

    // The key the settings hold an app by: its profile and package.
    fun key(userSerial: Long, packageName: String): String = "$userSerial/$packageName"

    // Whether opening the app waits on a pause now.
    fun wanted(prefs: LauncherPrefs, key: String, nowMs: Long): Boolean =
        key in prefs.modeCalmPauseApps && CalmMode.on(prefs) &&
            opened[key]?.let { nowMs - it < GRACE_MS } != true

    // The pause, over `context`; `open` runs if the user chooses Open.
    fun show(context: Context, prefs: LauncherPrefs, key: String, label: CharSequence, open: () -> Unit) {
        val opens = opensToday(context, key)
        var left = prefs.modeCalmPauseSeconds
        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(label)
            .setMessage(text(context, opens, left))
            .setPositiveButton(R.string.calm_pause_open) { _, _ ->
                opened[key] = System.currentTimeMillis()
                count(context, key, opens + 1)
                open()
            }
            .setNegativeButton(R.string.calm_pause_not_now, null)
            .create()
        val handler = Handler(Looper.getMainLooper())
        val tick = object : Runnable {
            override fun run() {
                left -= 1
                dialog.setMessage(text(context, opens, left))
                if (left > 0) handler.postDelayed(this, SECOND_MS) else openButton(dialog)?.isEnabled = true
            }
        }
        dialog.setOnShowListener {
            openButton(dialog)?.isEnabled = false
            handler.postDelayed(tick, SECOND_MS)
        }
        dialog.setOnDismissListener { handler.removeCallbacks(tick) }
        dialog.show()
    }

    private fun openButton(dialog: AlertDialog) = dialog.getButton(AlertDialog.BUTTON_POSITIVE)

    private fun text(context: Context, opens: Int, left: Int): String {
        val wait = if (left > 0) {
            context.getString(R.string.calm_pause_wait, left)
        } else {
            context.getString(R.string.calm_pause_ready)
        }
        return context.getString(R.string.calm_pause_opens, opens) + "\n\n" + wait
    }

    // Today's opens of each app through a pause, by "date|key"; other days
    // go as a new one is counted.
    private fun opensToday(context: Context, key: String): Int =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt("${LocalDate.now()}|$key", 0)

    private fun count(context: Context, key: String, opens: Int) {
        val store = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val today = "${LocalDate.now()}|"
        val stale = store.all.keys.filterNot { it.startsWith(today) }
        store.edit {
            stale.forEach(::remove)
            putInt(today + key, opens)
        }
    }
}
