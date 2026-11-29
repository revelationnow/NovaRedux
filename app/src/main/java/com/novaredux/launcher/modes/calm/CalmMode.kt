package com.novaredux.launcher.modes.calm

import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.data.PrefWrite
import com.novaredux.launcher.modes.Hold
import com.novaredux.launcher.modes.Mode
import com.novaredux.launcher.modes.WindowFilter
import com.novaredux.launcher.modes.WindowLook
import com.novaredux.launcher.ui.DrawerStyle
import java.time.LocalDateTime

// Calm mode (#29): a phone that pulls at you less. Much of the pull is red
// dots, a peek at the newest message and rows of apps picked for you; with
// the mode on, none of them shows: no badges or notification text on icons,
// no suggested apps in the drawer or in search, no web suggestions, no feed,
// and the drawer a plain list. A grey screen and names without icons are
// its options. It decides what shows; with E-ink mode on too, E-ink mode
// decides how things draw and move (ModeLayer's order).
object CalmMode : Mode {

    // The time it reads its schedules at; a test sets its own.
    internal var clock: () -> LocalDateTime = LocalDateTime::now

    override fun on(prefs: LauncherPrefs): Boolean = prefs.modeCalm || byScheduleNow(prefs)

    override val reason: Int = R.string.mode_held_by_calm

    override val holds: List<Hold> = listOf(
        Hold(R.string.badges) { it.copy(badges = false) },
        Hold(R.string.notification_text_apps) { it.copy(notificationTextApps = emptySet()) },
        Hold(R.string.drawer_frequent_row) { it.copy(drawerFrequentRow = false) },
        Hold(R.string.search_show_apps_row) { it.copy(searchShowAppsRow = false) },
        Hold(R.string.search_suggested_shortcuts) { it.copy(searchSuggestedShortcuts = false) },
        Hold(R.string.search_suggestions) { it.copy(searchSuggestions = false) },
        Hold(R.string.feed_enabled) { it.copy(feedEnabled = false) },
        Hold(R.string.drawer_style) { it.copy(drawerStyle = DrawerStyle.VERTICAL_LIST) },
        // The paused apps' notifications wait for Notification summary's
        // hours (#30), beside the user's own summary apps while that is on.
        Hold(R.string.notification_summary, R.string.summary_apps, applies = { it.modeCalmHoldNotifications }) {
            it.copy(
                notificationSummary = true,
                summaryApps = (if (it.notificationSummary) it.summaryApps else emptySet()) + it.modeCalmPauseApps
            )
        }
    )

    override fun look(prefs: LauncherPrefs): WindowLook? =
        WindowLook(filter = WindowFilter.GREY).takeIf { prefs.modeCalmGrey }

    override fun nextChange(prefs: LauncherPrefs, now: LocalDateTime): LocalDateTime? =
        CalmSchedule.all(prefs.modeCalmSchedules).mapNotNull { it.nextEdge(now) }.minOrNull()

    // Names without icons in the list drawer, the option, while it is on.
    fun namesOnly(prefs: LauncherPrefs): Boolean = prefs.modeCalmNamesOnly && on(prefs)

    // A schedule has it on now, and it wasn't turned off for this stretch.
    fun byScheduleNow(prefs: LauncherPrefs): Boolean {
        val now = clock()
        val skipped = runCatching { LocalDateTime.parse(prefs.modeCalmSkipUntil) }.getOrNull()
        return (skipped == null || !now.isBefore(skipped)) &&
            CalmSchedule.all(prefs.modeCalmSchedules).any { it.activeAt(now) }
    }

    // The writes that turn it on or off from these settings, the switch's,
    // the action's and the tile's alike. Off during a scheduled stretch, it
    // stays off until the stretch ends.
    fun turn(on: Boolean, prefs: LauncherPrefs): List<PrefWrite<*>> {
        val now = clock()
        val until = if (on) null else stretchEnd(prefs, now)
        return listOf(
            PrefWrite(Pref.modeCalm, on),
            PrefWrite(Pref.modeCalmSkipUntil, until?.toString().orEmpty())
        )
    }

    // When the scheduled stretch on now ends: the latest end of those on.
    private fun stretchEnd(prefs: LauncherPrefs, now: LocalDateTime): LocalDateTime? =
        CalmSchedule.all(prefs.modeCalmSchedules).mapNotNull { it.endOfStretch(now) }.maxOrNull()
}
