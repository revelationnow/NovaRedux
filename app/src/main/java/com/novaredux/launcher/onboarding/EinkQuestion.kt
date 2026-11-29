package com.novaredux.launcher.onboarding

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.novaredux.launcher.R

// The first run on a device from an e-paper maker (EinkDevices) offers E-ink
// mode once (#27); it never turns on by itself. `answer` gets true for on.
internal object EinkQuestion {

    fun ask(context: Context, answer: (on: Boolean) -> Unit) {
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.onboarding_eink_title)
            .setMessage(R.string.onboarding_eink_message)
            .setPositiveButton(R.string.onboarding_eink_on) { _, _ -> answer(true) }
            .setNegativeButton(R.string.onboarding_eink_not_now) { _, _ -> answer(false) }
            .setCancelable(false)
            .show()
    }
}
