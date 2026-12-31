package com.novaredux.launcher.modes.calm

import com.novaredux.launcher.R
import com.novaredux.launcher.data.ItemType
import com.novaredux.launcher.data.LauncherItem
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
// its options, and only chosen apps (#34). It decides what shows; with
// E-ink mode on too, E-ink mode decides how things draw and move
// (ModeLayer's order).
object CalmMode : Mode {

    // The time it reads its schedules at; a test sets its own.
    internal var clock: () -> LocalDateTime = LocalDateTime::now

    override fun on(prefs: LauncherPrefs): Boolean = prefs.modeCalm || byScheduleNow(prefs)

    override val reason: Int = R.string.mode_held_by_calm

    override val holds: List<Hold> = listOf(
        // The settings in effect say the mode is on while it is, by its
        // schedules too, so a stretch's start or end changes them even where
        // nothing else would: every screen keyed to them looks again, its
        // names only and chosen apps with it. No row is held by this one.
        Hold { it.copy(modeCalm = true) },
        Hold(R.string.badges) { it.copy(badges = false) },
        Hold(R.string.notification_text_apps) { it.copy(notificationTextApps = emptySet()) },
        Hold(R.string.drawer_frequent_row) { it.copy(drawerFrequentRow = false) },
        Hold(R.string.minimal_recents) { it.copy(more = it.more.copy(modeMinimalRecents = 0)) },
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

    // Names without icons in the drawer, the option, while it is on.
    fun namesOnly(prefs: LauncherPrefs): Boolean = prefs.modeCalmNamesOnly && on(prefs)

    // Only chosen apps (#34): while the mode is on with the option and a
    // choice made, the chosen apps' drawer keys; null while every app shows.
    fun chosen(prefs: LauncherPrefs): Set<String>? =
        prefs.modeCalmChosenApps.takeIf { prefs.modeCalmOnlyChosen && it.isNotEmpty() && on(prefs) }

    // Whether an app shows: one of those chosen, or NovaRedux's own (`own`,
    // its package: its Settings is where the mode turns off). With no class,
    // a package shows while any of its activities is chosen.
    fun showsApp(
        chosen: Set<String>?,
        userSerial: Long,
        packageName: String?,
        className: String?,
        own: String
    ): Boolean {
        if (chosen == null || packageName == null || packageName == own) return true
        val app = "$userSerial/$packageName/"
        return if (className.isNullOrEmpty()) chosen.any { it.startsWith(app) } else "$app$className" in chosen
    }

    // Whether a home screen item shows: an app or a shortcut by its app, a
    // folder while one of its members does, a widget always.
    fun showsItem(chosen: Set<String>?, item: LauncherItem, own: String, members: () -> List<LauncherItem>): Boolean =
        when {
            chosen == null -> true
            item.itemType == ItemType.FOLDER ->
                members().let { all -> all.isEmpty() || all.any { showsItem(chosen, it, own) { emptyList() } } }
            item.itemType == ItemType.WIDGET -> true
            else -> showsApp(chosen, item.userSerial, item.packageName, item.className, own)
        }

    // A schedule has it on now, and it wasn't turned off for this stretch.
    // Asked at every drawer row and Settings row drawn: with no schedule it
    // reads nothing, and an empty skip isn't parsed, as a failed parse
    // throws.
    fun byScheduleNow(prefs: LauncherPrefs): Boolean {
        if (prefs.modeCalmSchedules.isEmpty()) return false
        val now = clock()
        val skipped = prefs.modeCalmSkipUntil.takeIf { it.isNotEmpty() }
            ?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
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
