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
import com.novaredux.launcher.R
import com.novaredux.launcher.SettingsActivity
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.runLogged
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Calm mode's Grey screen for the whole phone, with Android's own greyscale
// where the phone has it (#36). From Android 15 an app with Do Not Disturb
// access may keep a mode of its own (an automatic zen rule) whose device
// effects grey the display, the greyscale Bedtime mode uses. NovaRedux's
// blocks no notification (INTERRUPTION_FILTER_ALL), can't be started by
// hand, and is on exactly while Grey screen is in effect: off when Calm mode
// goes off, gone when Grey screen is turned off.
//
// NovaRedux's own grey filter (CalmMode.look) stays on as well, so a phone
// that leaves the effect out still shows NovaRedux grey, and one without
// the API or the access gets that alone.
object CalmGreyscale {

    // Ours among the app's rules, known by its condition. Lazy, as unit
    // tests have no Uri.
    private val CONDITION: Uri by lazy { "novaredux://modes/calm/grey".toUri() }

    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.VANILLA_ICE_CREAM)
    fun supported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

    // Do Not Disturb access, given in Android's settings (notification
    // access brings it too).
    fun allowed(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return supported() && manager?.isNotificationPolicyAccessGranted == true
    }

    // While Grey screen is in effect.
    fun wanted(prefs: LauncherPrefs): Boolean = prefs.modeCalmGrey && CalmMode.on(prefs)

    // Android's Do Not Disturb access page, where NovaRedux can be allowed.
    fun openAccess(context: Context) {
        runLogged("open do not disturb access") {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
    }

    // Follows the settings in effect, whose clock ticks at every activity's
    // resume: access allowed in Android's settings takes effect on coming
    // back.
    fun install(app: Application, prefs: Flow<LauncherPrefs>) {
        if (!supported()) return
        MainScope().launch {
            prefs.map { Want(wanted(it), it.modeCalmGrey, allowed(app)) }
                .distinctUntilChanged()
                .collect { want ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        runLogged("calm greyscale") { apply(app, want) }
                    }
                }
        }
    }

    private data class Want(val on: Boolean, val grey: Boolean, val allowed: Boolean)

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun apply(context: Context, want: Want) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!want.allowed || manager == null) return
        val id = manager.automaticZenRules.entries.firstOrNull { it.value.conditionId == CONDITION }?.key
        when {
            want.on -> manager.setAutomaticZenRuleState(
                id ?: manager.addAutomaticZenRule(rule(context)),
                condition(context, Condition.STATE_TRUE)
            )
            id != null && !want.grey -> manager.removeAutomaticZenRule(id)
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
