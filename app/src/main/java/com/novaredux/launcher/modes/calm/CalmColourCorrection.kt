package com.novaredux.launcher.modes.calm

import android.Manifest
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

// Calm mode's Grey screen for the whole phone through color correction
// (#37): Android's accessibility Color correction set to Grayscale. It works
// on phones whose Android leaves out the greyscale of NovaRedux's own mode
// (Samsung's One UI, which lists it as Accessibility > Color correction >
// Grayscale) and on Android before 15, which has no such mode. Its two
// settings are secure ones, which an app may write only with
// WRITE_SECURE_SETTINGS. No screen in Android grants that: a command from a
// computer does, once (grantCommand).
//
// What color correction was before is kept, and put back as Grey screen
// goes out of effect, unless it was changed in the meantime: someone who
// turned color correction off or picked another filter keeps that.
object CalmColourCorrection {

    const val ENABLED = "accessibility_display_daltonizer_enabled"
    const val FILTER = "accessibility_display_daltonizer"

    // AccessibilityManager.DALTONIZER_SIMULATE_MONOCHROMACY, the filter
    // Android's settings call Grayscale.
    const val GREYSCALE = "0"
    private const val ON = "1"
    private const val OFF = "0"

    // Where the two settings are read and written: Android's secure
    // settings, or a map under the unit tests. A null value removes one.
    interface Store {
        fun get(name: String): String?
        fun put(name: String, value: String?)
    }

    // What color correction was before Grey screen, kept across restarts
    // until it is put back.
    interface Kept {
        fun load(): Before?
        fun save(before: Before?)
    }

    data class Before(val enabled: String?, val filter: String?)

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

    // Keeps what is there, unless what was kept before is still in place
    // (NovaRedux's own grey, from before a restart).
    fun turnOn(store: Store, kept: Kept) {
        if (kept.load() == null || !isGrey(store)) kept.save(Before(store.get(ENABLED), store.get(FILTER)))
        store.put(FILTER, GREYSCALE)
        store.put(ENABLED, ON)
    }

    fun turnOff(store: Store, kept: Kept) {
        val before = kept.load() ?: return
        if (isGrey(store)) {
            store.put(FILTER, before.filter)
            store.put(ENABLED, before.enabled ?: OFF)
        }
        kept.save(null)
    }

    fun isGrey(store: Store): Boolean = store.get(ENABLED) == ON && store.get(FILTER) == GREYSCALE

    fun store(context: Context): Store = SecureStore(context.contentResolver)

    fun kept(context: Context): Kept = KeptBefore(context)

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
            return Before(prefs.getString(ENABLED, null), prefs.getString(FILTER, null))
        }

        override fun save(before: Before?) {
            prefs.edit(commit = true) {
                clear()
                if (before != null) {
                    putBoolean(KEPT, true)
                    putString(ENABLED, before.enabled)
                    putString(FILTER, before.filter)
                }
            }
        }
    }

    private const val FILE = "calm_color_correction"
    private const val KEPT = "kept"
}
