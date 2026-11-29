package com.novaredux.launcher.modes.eink

import android.view.KeyEvent
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.PageTurner

// E-ink mode's page keys (#28): volume down and an e-reader's page-forward
// button go a page on, volume up and page-back a page back, on the home
// screen and in the drawer, instead of a swipe that e-paper draws poorly.
// A key nothing turns for (a folder or search open) changes the volume as
// ever; one that turned a page is kept from the system to its release.
object EinkKeys {

    // The key whose press turned a page, till it is let go.
    private var turning: Int? = null

    fun handle(keyCode: Int, action: Int, repeat: Int, prefs: LauncherPrefs, pages: PageTurner): Boolean {
        val forward = forward(keyCode)
        if (forward == null || !prefs.modeEink || !prefs.modeEinkPageKeys) return false
        return when (action) {
            KeyEvent.ACTION_DOWN -> {
                if (repeat == 0) turning = keyCode.takeIf { pages.turn(forward) }
                turning == keyCode
            }
            KeyEvent.ACTION_UP -> (turning == keyCode).also { if (it) turning = null }
            else -> false
        }
    }

    private fun forward(keyCode: Int): Boolean? = when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> true
        KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_PAGE_UP -> false
        else -> null
    }
}
