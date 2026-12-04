package com.novaredux.launcher.modes

import android.Manifest
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.edit
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.calm.CalmGreyscale
import com.novaredux.launcher.modes.colorblind.ColorBlindMode
import com.novaredux.launcher.runLogged
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// The modes on the whole phone through Android's accessibility Color
// correction (#37, #39), for power users: with Modes > Advanced's switch on
// (modeSystemColor) and WRITE_SECURE_SETTINGS, which no screen in Android
// grants, only a command over adb (grantCommand), given once. Calm mode's
// Grey screen sets it to Grayscale, which works on every Android NovaRedux
// runs on, Samsung's included (One UI lists it as Accessibility > Color
// correction > Grayscale); Color blind mode sets it to its filter. Grey wins
// while both are on.
//
// What color correction was before is kept, and put back as the modes go
// out of effect, unless it was changed in the meantime: someone who turned
// color correction off or picked another filter keeps that.
object ColorCorrection {

    const val ENABLED = "accessibility_display_daltonizer_enabled"
    const val FILTER = "accessibility_display_daltonizer"

    // AccessibilityManager's DALTONIZER_ values: Android's settings call
    // them Grayscale, Green-red, Red-green and Blue-yellow.
    const val GREYSCALE = "0"
    const val PROTANOMALY = 11
    const val DEUTERANOMALY = 12
    const val TRITANOMALY = 13
    private const val ON = "1"
    private const val OFF = "0"

    // Where the two settings are read and written: Android's secure
    // settings, or a map under the unit tests. A null value removes one.
    interface Store {
        fun get(name: String): String?
        fun put(name: String, value: String?)
    }

    // What color correction was before, and the filter NovaRedux set, kept
    // across restarts until it is put back.
    interface Kept {
        fun load(): Before?
        fun save(before: Before?)
    }

    data class Before(val enabled: String?, val filter: String?, val ours: String = GREYSCALE)

    fun allowed(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    // The command that grants it to this build of NovaRedux.
    fun grantCommand(context: Context): String =
        "adb shell pm grant ${context.packageName} ${Manifest.permission.WRITE_SECURE_SETTINGS}"

    // The command on the clipboard, for a computer or a shell on the phone.
    // Android 13+ confirms a copy itself.
    fun copyGrantCommand(context: Context) {
        context.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("NovaRedux", grantCommand(context)))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
        }
    }

    // The filter the modes want on the whole phone, or null for none.
    fun wanted(prefs: LauncherPrefs, allowed: Boolean): String? = when {
        !prefs.more.modeSystemColor || !allowed -> null
        CalmGreyscale.wanted(prefs) -> GREYSCALE
        ColorBlindMode.on(prefs) -> prefs.more.modeColorBlindFilter.toString()
        else -> null
    }

    // Follows the settings in effect, whose clock ticks at every activity's
    // resume, so a command run from a computer takes effect on coming back.
    // Off the main thread: what was there is kept in a file.
    fun install(app: Application, prefs: Flow<LauncherPrefs>) {
        MainScope().launch {
            prefs.map { wanted(it, allowed(app)) }
                .distinctUntilChanged()
                .collect { filter ->
                    withContext(Dispatchers.IO) { runLogged("system color correction") { apply(app, filter) } }
                }
        }
    }

    private fun apply(context: Context, filter: String?) {
        if (!allowed(context)) return
        val store = SecureStore(context.contentResolver)
        val kept = KeptBefore(context)
        if (filter != null) turnOn(store, kept, filter) else turnOff(store, kept)
    }

    // Keeps what is there, unless NovaRedux's own filter is still in place
    // (from before a restart, or another mode's).
    fun turnOn(store: Store, kept: Kept, filter: String) {
        val before = kept.load()
        if (before == null || !isOurs(store, before.ours)) {
            kept.save(Before(store.get(ENABLED), store.get(FILTER), filter))
        } else if (before.ours != filter) {
            kept.save(before.copy(ours = filter))
        }
        store.put(FILTER, filter)
        store.put(ENABLED, ON)
    }

    fun turnOff(store: Store, kept: Kept) {
        val before = kept.load() ?: return
        if (isOurs(store, before.ours)) {
            store.put(FILTER, before.filter)
            store.put(ENABLED, before.enabled ?: OFF)
        }
        kept.save(null)
    }

    fun isOurs(store: Store, filter: String): Boolean = store.get(ENABLED) == ON && store.get(FILTER) == filter

    private class SecureStore(private val resolver: ContentResolver) : Store {
        override fun get(name: String): String? = Settings.Secure.getString(resolver, name)

        override fun put(name: String, value: String?) {
            Settings.Secure.putString(resolver, name, value)
        }
    }

    // A file of its own, which Android's backup leaves out (it takes the
    // app's files, not its shared preferences): it belongs to this phone.
    private class KeptBefore(context: Context) : Kept {
        private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

        override fun load(): Before? {
            if (!prefs.getBoolean(KEPT, false)) return null
            val ours = prefs.getString(OURS, null) ?: GREYSCALE
            return Before(prefs.getString(ENABLED, null), prefs.getString(FILTER, null), ours)
        }

        override fun save(before: Before?) {
            prefs.edit(commit = true) {
                clear()
                if (before != null) {
                    putBoolean(KEPT, true)
                    putString(ENABLED, before.enabled)
                    putString(FILTER, before.filter)
                    putString(OURS, before.ours)
                }
            }
        }
    }

    private const val FILE = "calm_color_correction"
    private const val KEPT = "kept"
    private const val OURS = "ours"
}
