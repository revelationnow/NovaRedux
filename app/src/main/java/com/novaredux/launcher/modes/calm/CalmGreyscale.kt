package com.novaredux.launcher.modes.calm

import android.app.Application
import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.Condition
import android.service.notification.ZenDeviceEffects
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import com.novaredux.launcher.Diagnostics
import com.novaredux.launcher.R
import com.novaredux.launcher.SettingsActivity
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.runLogged
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Calm mode's Grey screen for the whole phone, with Android's own greyscale
// where the phone has it (#36, #37), in one of two ways (Way):
//  - Color correction's Grayscale (CalmColourCorrection), for power users:
//    with Modes > Advanced's switch on (modeSystemColor) and
//    WRITE_SECURE_SETTINGS granted over adb. It works on every Android
//    NovaRedux runs on, Samsung's included, so it comes first.
//  - From Android 15, a mode of NovaRedux's own (an automatic zen rule)
//    whose device effects grey the display, the greyscale Bedtime mode uses,
//    once NovaRedux has Do Not Disturb access. It blocks no notification
//    (INTERRUPTION_FILTER_ALL), can't be started by hand, and is on exactly
//    while Grey screen is in effect: off when Calm mode goes off, gone when
//    Grey screen is turned off or color correction takes over. Some phones
//    keep the mode but leave its greyscale out (Samsung's One UI 7, #37).
//
// NovaRedux's own grey filter (CalmMode.look) stays on as well, so a phone
// that leaves the effect out still shows NovaRedux grey, and one with
// neither way gets that alone.
object CalmGreyscale {

    enum class Way {
        COLOR_CORRECTION, ANDROID_MODE, NONE;

        companion object {
            fun of(colorCorrection: Boolean, mode: Boolean): Way = when {
                colorCorrection -> COLOR_CORRECTION
                mode -> ANDROID_MODE
                else -> NONE
            }
        }
    }

    // Ours among the app's rules, known by its condition. Lazy, as unit
    // tests have no Uri.
    private val CONDITION: Uri by lazy { "novaredux://modes/calm/grey".toUri() }

    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.VANILLA_ICE_CREAM)
    fun supported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

    // Do Not Disturb access, given in Android's settings (notification
    // access brings it too), on an Android with the mode.
    fun modeAllowed(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return supported() && manager?.isNotificationPolicyAccessGranted == true
    }

    fun way(context: Context, prefs: LauncherPrefs): Way =
        Way.of(prefs.more.modeSystemColor && CalmColourCorrection.allowed(context), modeAllowed(context))

    // While Grey screen is in effect.
    fun wanted(prefs: LauncherPrefs): Boolean = prefs.modeCalmGrey && CalmMode.on(prefs)

    // Android's Do Not Disturb access page, where NovaRedux can be allowed.
    fun openAccess(context: Context) {
        runLogged("open do not disturb access") {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
    }

    // Follows the settings in effect, whose clock ticks at every activity's
    // resume: access allowed in Android's settings, or the command run, takes
    // effect on coming back. Off the main thread: color correction keeps
    // what it was in a file.
    fun install(app: Application, prefs: Flow<LauncherPrefs>) {
        MainScope().launch {
            prefs.map { Want(wanted(it), it.modeCalmGrey, way(app, it)) }
                .distinctUntilChanged()
                .collect { want ->
                    withContext(Dispatchers.IO) { runLogged("calm greyscale") { apply(app, want) } }
                }
        }
    }

    private data class Want(val on: Boolean, val grey: Boolean, val way: Way)

    // Each way follows Want while it is the one in use, and goes back to how
    // it was while it isn't.
    private fun apply(context: Context, want: Want) {
        if (CalmColourCorrection.allowed(context)) {
            val store = CalmColourCorrection.store(context)
            val kept = CalmColourCorrection.kept(context)
            if (want.on && want.way == Way.COLOR_CORRECTION) {
                CalmColourCorrection.turnOn(store, kept)
            } else {
                CalmColourCorrection.turnOff(store, kept)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && modeAllowed(context)) {
            val mine = want.way == Way.ANDROID_MODE
            applyMode(context, on = want.on && mine, keep = want.grey && mine)
        }
    }

    // keep: the mode stays, off, for the next time Grey screen is in effect.
    // An Android that keeps the mode off once asked to turn it on says so in
    // the crash log, the file a tester can send (Settings > About > Crash log).
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun applyMode(context: Context, on: Boolean, keep: Boolean) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val id = manager.automaticZenRules.entries.firstOrNull { it.value.conditionId == CONDITION }?.key
        when {
            on -> {
                val mode = id ?: manager.addAutomaticZenRule(rule(context))
                manager.setAutomaticZenRuleState(mode, condition(context, Condition.STATE_TRUE))
                val state = manager.getAutomaticZenRuleState(mode)
                if (state != Condition.STATE_TRUE) {
                    Diagnostics.note("calm greyscale", "Android left NovaRedux's greyscale mode off (state $state)")
                }
            }
            id != null && !keep -> manager.removeAutomaticZenRule(id)
            id != null -> manager.setAutomaticZenRuleState(id, condition(context, Condition.STATE_FALSE))
        }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun rule(context: Context): AutomaticZenRule =
        AutomaticZenRule.Builder(context.getString(R.string.mode_calm_rule_name), CONDITION)
            .setType(AutomaticZenRule.TYPE_OTHER)
            .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            .setDeviceEffects(ZenDeviceEffects.Builder().setShouldDisplayGrayscale(true).build())
            .setConfigurationActivity(ComponentName(context, SettingsActivity::class.java))
            .setTriggerDescription(context.getString(R.string.mode_calm_rule_trigger))
            .setManualInvocationAllowed(false)
            .build()

    private fun condition(context: Context, state: Int) =
        Condition(CONDITION, context.getString(R.string.mode_calm_rule_name), state)
}
