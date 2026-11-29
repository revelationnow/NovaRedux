package com.novaredux.launcher.modes

import android.content.Context
import android.view.KeyEvent
import android.view.View
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.calm.CalmPause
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

    // An app about to open from the home screen: true if a mode took the
    // open over (Calm mode's pause, #30), to run `open` itself if chosen.
    fun opening(context: Context, prefs: LauncherPrefs, app: Opening, open: () -> Unit): Boolean {
        val key = CalmPause.key(app.userSerial, app.packageName)
        if (!CalmPause.wanted(prefs, key, System.currentTimeMillis())) return false
        CalmPause.show(context, prefs, key, app.label, open)
        return true
    }

    // An app about to open: its profile, package and name.
    class Opening(val userSerial: Long, val packageName: String, val label: CharSequence)
}

// The pages of whatever the home screen shows, turned one on or one back;
// false where nothing there turns.
fun interface PageTurner {
    fun turn(forward: Boolean): Boolean
}
