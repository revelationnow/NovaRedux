package com.novaredux.launcher

import android.app.Application
import android.util.Log
import com.novaredux.launcher.data.DeviceProfile
import com.novaredux.launcher.ui.AnimationScale
import com.novaredux.launcher.ui.theme.ThemeEngine
import com.novaredux.launcher.ui.theme.ThemeMode
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File

class NovaReduxApp : Application() {

    // The app's one set of services (AppGraph); every screen draws from it.
    val graph: AppGraph by lazy { AppGraph(this) }

    // Before anything opens a store, files from before the rename take
    // their new names (StoreFiles).
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base)
        com.novaredux.launcher.data.StoreFiles.renameOld(base.filesDir)
    }

    override fun onCreate() {
        super.onCreate()
        installCrashHandler()
        Diagnostics.install(this)
        com.novaredux.launcher.data.StoreRecovery.install(this)
        applyStoredTheme()
        followLauncherAnimations()
        com.novaredux.launcher.modes.ModeWindows.install(this, graph.preferences.flow)
        // A timeout lock the app went away during leaves the screen timeout
        // short; it is put back here.
        com.novaredux.launcher.ui.TimeoutLock.restore(this)
    }

    // The launcher's animations follow its own switch, whatever the
    // system's animation setting (ui/AnimationScale).
    private fun followLauncherAnimations() {
        AnimationScale.install(this)
        MainScope().launch {
            graph.preferences.flow.map { !it.disableAnimations }.distinctUntilChanged()
                .collect(AnimationScale::setLauncherAnimations)
        }
    }

    // Night mode must be set before the first activity inflates anything, so
    // this one preference read is deliberately synchronous.
    private fun applyStoredTheme() {
        runLogged("apply stored theme") {
            val preferences = graph.preferences
            val prefs = runBlocking {
                // Before the first snapshot, so the launcher's first frame is
                // already on the grid this screen deserves.
                preferences.applyDeviceProfileOnce(DeviceProfile.forDevice(this@NovaReduxApp))
                // An unreadable store came back empty: the newest automatic
                // backup goes in before anything reads the settings.
                com.novaredux.launcher.data.StoreRecovery.recover(
                    this@NovaReduxApp, graph.repository, preferences, graph.catalog
                )
                preferences.snapshot()
            }
            ThemeEngine.applyMode(this@NovaReduxApp, prefs)
        }
    }

    private fun installCrashHandler() {
        val fallback = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                crashLog(this@NovaReduxApp).appendText(
                    "\n$CRASH_ENTRY${java.time.Instant.now()} ===\n" +
                        "Version: ${versionLabel(this@NovaReduxApp)}\n" +
                        "Thread: ${thread.name}\n" +
                        Log.getStackTraceString(throwable) +
                        "\n"
                )
            }
            fallback?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        // Every entry opens with this marker, so a count of lines starting
        // with it is the number of crashes on record.
        const val CRASH_ENTRY = "=== "

        // Settings > About shares it: without a crash reporter, it is the
        // only way a tester's stack traces get back to the developer. Never
        // in Android's backups (backup_rules.xml, data_extraction_rules.xml
        // name it).
        fun crashLog(context: android.content.Context): File =
            File(context.filesDir, com.novaredux.launcher.data.StoreFiles.CRASH_LOG)

        fun crashCount(context: android.content.Context): Int = runCatching {
            crashLog(context).takeIf { it.exists() }
                ?.useLines { lines -> lines.count { it.startsWith(CRASH_ENTRY) } }
        }.getOrNull() ?: 0

        // "0.1 (1)": versionName and versionCode, as About shows them.
        fun versionLabel(context: android.content.Context): String? = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "${info.versionName} (${androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(info)})"
        }.getOrNull()
    }
}
