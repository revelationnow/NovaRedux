package com.novaredux.launcher.modes.calm

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs

// Calm mode's wait to turn it off early (#30), an option: half a minute
// before Turn off can be pressed, so turning it off is a choice too.
object CalmOffWait {

    private const val WAIT_SECONDS = 30
    private const val SECOND_MS = 1_000L

    // Whether turning it off from these settings waits.
    fun wanted(prefs: LauncherPrefs): Boolean = prefs.modeCalmOffWait && CalmMode.on(prefs)

    // `off` runs once the wait is over and Turn off is pressed.
    fun ask(context: Context, off: () -> Unit): AlertDialog {
        var left = WAIT_SECONDS
        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(R.string.mode_calm)
            .setMessage(context.getString(R.string.calm_off_wait, left))
            .setPositiveButton(R.string.calm_off_turn_off) { _, _ -> off() }
            .setNegativeButton(R.string.calm_off_keep, null)
            .create()
        val handler = Handler(Looper.getMainLooper())
        val tick = object : Runnable {
            override fun run() {
                left -= 1
                if (left > 0) {
                    dialog.setMessage(context.getString(R.string.calm_off_wait, left))
                    handler.postDelayed(this, SECOND_MS)
                } else {
                    dialog.setMessage(context.getString(R.string.calm_off_ready))
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = true
                }
            }
        }
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = false
            handler.postDelayed(tick, SECOND_MS)
        }
        dialog.setOnDismissListener { handler.removeCallbacks(tick) }
        return dialog
    }
}
