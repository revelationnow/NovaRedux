package com.novaredux.launcher.modes

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.novaredux.launcher.data.LauncherPrefs
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime

// When the modes look at the time again (#29): a mode on a schedule turns on
// and off at its edges, which no write to the store announces. A tick at
// each edge, and as any NovaRedux screen comes to the front, since a wait
// doesn't count the time a phone spends asleep. LauncherPreferences lays
// the modes over the settings again on each.
object ModeClock {

    private val tick = MutableStateFlow(0L)
    val ticks: StateFlow<Long> = tick

    fun install(app: Application, stored: Flow<LauncherPrefs>) {
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) = again()
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        MainScope().launch {
            stored.collectLatest { prefs ->
                while (true) {
                    val now = LocalDateTime.now()
                    val next = ModeLayer.nextChange(prefs, now) ?: break
                    delay(Duration.between(now, next).toMillis().coerceAtLeast(1L))
                    again()
                }
            }
        }
    }

    private fun again() {
        tick.value = tick.value + 1
    }
}
