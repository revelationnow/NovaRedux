package com.novaredux.launcher.modes

import android.view.KeyEvent
import android.view.View
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.eink.EinkKeys
import com.novaredux.launcher.modes.eink.EinkRefresh

// The moments on the home screen a mode acts on (#26). The screens call in
// here and know nothing of the modes behind it.
object ModeEvents {

    // The drawer or a folder has closed, in the window `view` is in.
    fun closed(view: View) = EinkRefresh.afterClose(view)

    // A key the home screen is about to hand on: true if a mode took it
    // (E-ink mode's page keys, #28).
    fun key(event: KeyEvent, prefs: LauncherPrefs, pages: PageTurner): Boolean =
        EinkKeys.handle(event.keyCode, event.action, event.repeatCount, prefs, pages)
}

// The pages of whatever the home screen shows, turned one on or one back;
// false where nothing there turns.
fun interface PageTurner {
    fun turn(forward: Boolean): Boolean
}
