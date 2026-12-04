package com.novaredux.launcher.modes

import android.app.Application
import com.novaredux.launcher.data.LauncherPreferences
import com.novaredux.launcher.modes.calm.CalmGreyscale
import com.novaredux.launcher.modes.eink.EinkRefresh

// What the modes set up as the app starts (#26): the window look, and
// whatever a mode watches for itself.
object Modes {

    fun install(app: Application, preferences: LauncherPreferences) {
        ModeWindows.install(app, preferences.flow)
        ModeClock.install(app, preferences.storedFlow)
        EinkRefresh.install(app)
        CalmGreyscale.install(app, preferences.flow)
        ColorCorrection.install(app, preferences.flow)
    }
}
