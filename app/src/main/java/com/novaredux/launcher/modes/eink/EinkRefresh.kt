package com.novaredux.launcher.modes.eink

import android.app.Activity
import android.app.Application
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import com.novaredux.launcher.LauncherActivity
import com.novaredux.launcher.appGraph
import com.novaredux.launcher.data.LauncherPrefs

// E-ink mode's refresh (#28). E-paper keeps faint traces of what it showed
// before; a screen of black and then of white makes the panel redraw every
// dot. Generic on purpose: no maker's own refresh call (Onyx's is hidden
// API), so it works the same on any panel and does nothing harmful on a
// phone. The Refresh screen action flashes at once; E-ink mode's options
// flash on coming home from an app and after the drawer or a folder closes.
object EinkRefresh {

    // Each colour held long enough for a panel's full update.
    private const val BLACK_MS = 160L
    private const val WHITE_MS = 160L

    // Time for what was just closed or opened to draw before the flash.
    private const val SETTLE_MS = 120L

    // Flashes the window `view` is in: black over all of it, then white,
    // then gone. Touches meanwhile land on the flash; one at a time.
    fun flash(view: View) {
        val window = view.rootView as? ViewGroup ?: return
        if (window.findViewWithTag<View>(TAG) != null) return
        val cover = View(view.context).apply {
            tag = TAG
            setBackgroundColor(Color.BLACK)
            isClickable = true
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val whole = ViewGroup.LayoutParams.MATCH_PARENT
        window.addView(cover, ViewGroup.LayoutParams(whole, whole))
        cover.postDelayed({ cover.setBackgroundColor(Color.WHITE) }, BLACK_MS)
        cover.postDelayed({ window.removeView(cover) }, BLACK_MS + WHITE_MS)
    }

    // The drawer or a folder has closed (ModeEvents). Not when it closed
    // for an app that is opening: home has lost the focus by then.
    fun afterClose(view: View) {
        if (!wanted(view) { it.modeEinkRefreshClose }) return
        view.postDelayed({ if (view.hasWindowFocus()) flash(view) }, SETTLE_MS)
    }

    // Home back in front after an app: the first resume after a stop.
    fun install(app: Application) {
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            private var away = false

            override fun onActivityStopped(activity: Activity) {
                if (activity is LauncherActivity) away = true
            }

            override fun onActivityResumed(activity: Activity) {
                if (activity !is LauncherActivity || !away) return
                away = false
                val root = activity.window.decorView
                if (wanted(root) { it.modeEinkRefreshHome }) root.postDelayed({ flash(root) }, SETTLE_MS)
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    private fun wanted(view: View, option: (LauncherPrefs) -> Boolean): Boolean =
        view.context.appGraph.preferences.latest?.let { it.modeEink && option(it) } == true

    private const val TAG = "novaredux.eink.refresh"
}
