package com.novaredux.launcher.modes.calm

import com.novaredux.launcher.R
import com.novaredux.launcher.data.ContainerType
import com.novaredux.launcher.data.ItemType
import com.novaredux.launcher.data.LauncherItem
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.data.PrefWrite
import com.novaredux.launcher.modes.ModeLayer
import com.novaredux.launcher.modes.WindowFilter
import com.novaredux.launcher.modes.WindowLook
import com.novaredux.launcher.ui.DrawerStyle
import java.time.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Calm mode (#29), alone and with E-ink mode. 30 November 2026 is a Monday.
class CalmModeTest {

    private val mine = LauncherPrefs(
        badges = true,
        notificationTextApps = setOf("0/com.example.chat/.Main"),
        drawerFrequentRow = true,
        searchShowAppsRow = true,
        searchSuggestedShortcuts = true,
        searchSuggestions = true,
        feedEnabled = true,
        drawerStyle = DrawerStyle.VERTICAL_GRID,
        gridRows = 7
    )
    private val weekdaysNineToFive = setOf("1,2,3,4,5@540-1020")
    private val own = "com.novaredux.launcher"
    private val mail = "0/com.example.mail/com.example.mail.Main"

    private fun at(hour: Int): () -> LocalDateTime = { LocalDateTime.of(2026, 11, 30, hour, 0) }

    private fun written(writes: List<PrefWrite<*>>): List<Pair<Any, Any>> = writes.map { it.spec to it.value }

    @After
    fun realTime() {
        CalmMode.clock = LocalDateTime::now
    }

    @Test
    fun `calm holds what pulls and leaves the rest`() {
        val on = mine.copy(modeCalm = true)
        val expected = on.copy(
            badges = false,
            notificationTextApps = emptySet(),
            drawerFrequentRow = false,
            searchShowAppsRow = false,
            searchSuggestedShortcuts = false,
            searchSuggestions = false,
            feedEnabled = false,
            drawerStyle = DrawerStyle.VERTICAL_LIST
        )
        assertEquals(expected, ModeLayer.applied(on))
        assertNull(ModeLayer.look(on))
        assertEquals(R.string.mode_held_by_calm, ModeLayer.heldBy(on, R.string.badges))
    }

    @Test
    fun `with E-ink mode on too, calm decides what shows and e-ink how it draws`() {
        val both = mine.copy(modeCalm = true, modeCalmGrey = true, modeEink = true)
        val held = ModeLayer.applied(both)
        assertEquals(DrawerStyle.PAGED_GRID, held.drawerStyle)
        assertFalse(held.badges)
        assertEquals(R.string.mode_held_by_eink, ModeLayer.heldBy(both, R.string.drawer_style))
        assertEquals(R.string.mode_held_by_calm, ModeLayer.heldBy(both, R.string.badges))
        assertEquals(WindowFilter.INK, ModeLayer.look(both)?.filter)
    }

    @Test
    fun `a grey screen is the grey filter over the wallpaper`() {
        val grey = mine.copy(modeCalm = true, modeCalmGrey = true)
        assertEquals(WindowLook(filter = WindowFilter.GREY), ModeLayer.look(grey))
        assertNull(ModeLayer.look(mine.copy(modeCalmGrey = true)))
    }

    @Test
    fun `a schedule turns it on in its stretch, and the next edge is when it turns off`() {
        val scheduled = mine.copy(modeCalmSchedules = weekdaysNineToFive)
        CalmMode.clock = at(10)
        assertTrue(CalmMode.on(scheduled))
        assertFalse(ModeLayer.applied(scheduled).badges)
        // The settings in effect say so, so a stretch's start always changes
        // them, even for settings the mode holds as they already were.
        assertTrue(ModeLayer.applied(scheduled).modeCalm)
        assertEquals(LocalDateTime.of(2026, 11, 30, 17, 0), ModeLayer.nextChange(scheduled, CalmMode.clock()))
        CalmMode.clock = at(18)
        assertFalse(CalmMode.on(scheduled))
        assertTrue(ModeLayer.applied(scheduled).badges)
        assertFalse(ModeLayer.applied(scheduled).modeCalm)
    }

    @Test
    fun `a stretch's start changes the settings in effect even when the mode holds none differently`() {
        val calmAlready = LauncherPrefs(
            badges = false,
            notificationTextApps = emptySet(),
            drawerFrequentRow = false,
            searchShowAppsRow = false,
            searchSuggestedShortcuts = false,
            searchSuggestions = false,
            feedEnabled = false,
            drawerStyle = DrawerStyle.VERTICAL_LIST,
            modeCalmNamesOnly = true,
            modeCalmSchedules = weekdaysNineToFive
        )
        CalmMode.clock = at(18)
        val before = ModeLayer.applied(calmAlready)
        CalmMode.clock = at(10)
        val after = ModeLayer.applied(calmAlready)
        assertTrue(before != after)
        assertTrue(CalmMode.namesOnly(after))
    }

    @Test
    fun `turned off in a scheduled stretch, it stays off until the stretch ends`() {
        val scheduled = mine.copy(modeCalmSchedules = weekdaysNineToFive)
        CalmMode.clock = at(10)
        assertEquals(
            listOf(Pref.modeCalm to false, Pref.modeCalmSkipUntil to "2026-11-30T17:00"),
            written(CalmMode.turn(false, scheduled))
        )
        val skipped = scheduled.copy(modeCalmSkipUntil = "2026-11-30T17:00")
        assertFalse(CalmMode.on(skipped))
        CalmMode.clock = { LocalDateTime.of(2026, 12, 1, 10, 0) }
        assertTrue(CalmMode.on(skipped))
    }

    @Test
    fun `turned on by hand, nothing is skipped`() {
        CalmMode.clock = at(10)
        val skipping = mine.copy(modeCalmSchedules = weekdaysNineToFive, modeCalmSkipUntil = "2026-11-30T17:00")
        val on = written(CalmMode.turn(true, skipping))
        assertEquals(listOf(Pref.modeCalm to true, Pref.modeCalmSkipUntil to ""), on)
    }

    @Test
    fun `the paused apps' notifications join Notification summary while calm is on`() {
        val holding = mine.copy(
            modeCalm = true,
            modeCalmHoldNotifications = true,
            modeCalmPauseApps = setOf("0/com.example.game"),
            summaryApps = setOf("0/com.example.news")
        )
        val held = ModeLayer.applied(holding)
        assertTrue(held.notificationSummary)
        assertEquals(setOf("0/com.example.game"), held.summaryApps)
        val withSummary = ModeLayer.applied(holding.copy(notificationSummary = true))
        assertEquals(setOf("0/com.example.news", "0/com.example.game"), withSummary.summaryApps)
        assertEquals(R.string.mode_held_by_calm, ModeLayer.heldBy(holding, R.string.summary_apps))
        val notHolding = holding.copy(modeCalmHoldNotifications = false)
        assertNull(ModeLayer.heldBy(notHolding, R.string.summary_apps))
        assertEquals(notHolding.summaryApps, ModeLayer.applied(notHolding).summaryApps)
    }

    @Test
    fun `a pause comes before a marked app while calm is on`() {
        val pausing = mine.copy(modeCalm = true, modeCalmPauseApps = setOf(CalmPause.key(0, "com.example.game")))
        assertTrue(CalmPause.wanted(pausing, "0/com.example.game", 0L))
        assertFalse(CalmPause.wanted(pausing, "0/com.example.mail", 0L))
        assertFalse(CalmPause.wanted(pausing.copy(modeCalm = false), "0/com.example.game", 0L))
    }

    @Test
    fun `names without icons only while calm is on`() {
        assertFalse(CalmMode.namesOnly(mine.copy(modeCalmNamesOnly = true)))
        assertTrue(CalmMode.namesOnly(mine.copy(modeCalmNamesOnly = true, modeCalm = true)))
    }

    @Test
    fun `Android's own greyscale is wanted while Grey screen is in effect`() {
        assertFalse(CalmGreyscale.wanted(mine.copy(modeCalmGrey = true)))
        assertFalse(CalmGreyscale.wanted(mine.copy(modeCalm = true)))
        assertTrue(CalmGreyscale.wanted(mine.copy(modeCalm = true, modeCalmGrey = true)))
        val scheduled = mine.copy(modeCalmGrey = true, modeCalmSchedules = weekdaysNineToFive)
        CalmMode.clock = at(10)
        assertTrue(CalmGreyscale.wanted(scheduled))
        CalmMode.clock = at(18)
        assertFalse(CalmGreyscale.wanted(scheduled))
    }

    @Test
    fun `with only chosen apps, those and NovaRedux's own show`() {
        val choosing = mine.copy(modeCalm = true, modeCalmOnlyChosen = true, modeCalmChosenApps = setOf(mail))
        val chosen = CalmMode.chosen(choosing)
        assertEquals(setOf(mail), chosen)
        assertTrue(CalmMode.showsApp(chosen, 0, "com.example.mail", "com.example.mail.Main", own))
        assertFalse(CalmMode.showsApp(chosen, 0, "com.example.mail", "com.example.mail.Compose", own))
        assertFalse(CalmMode.showsApp(chosen, 0, "com.example.game", "com.example.game.Main", own))
        // The work profile's copy is an app of its own.
        assertFalse(CalmMode.showsApp(chosen, 10, "com.example.mail", "com.example.mail.Main", own))
        // Its Settings is where the mode turns off.
        assertTrue(CalmMode.showsApp(chosen, 0, own, "$own.SettingsActivity", own))
        // A shortcut, known by its app alone, shows with one of its app's.
        assertTrue(CalmMode.showsApp(chosen, 0, "com.example.mail", null, own))
        assertFalse(CalmMode.showsApp(chosen, 0, "com.example.game", null, own))
    }

    @Test
    fun `every app shows with calm off, the option off or nothing chosen`() {
        val chosen = setOf(mail)
        assertNull(CalmMode.chosen(mine.copy(modeCalmOnlyChosen = true, modeCalmChosenApps = chosen)))
        assertNull(CalmMode.chosen(mine.copy(modeCalm = true, modeCalmChosenApps = chosen)))
        assertNull(CalmMode.chosen(mine.copy(modeCalm = true, modeCalmOnlyChosen = true)))
        assertTrue(CalmMode.showsApp(null, 0, "com.example.game", "com.example.game.Main", own))
    }

    @Test
    fun `a folder shows while one of its apps does, a widget always`() {
        val chosen = setOf(mail)
        fun member(id: String, pkg: String) = LauncherItem(
            id = id, itemType = ItemType.APP, container = ContainerType.FOLDER, folderId = "f",
            packageName = pkg, className = "$pkg.Main"
        )
        val folder = LauncherItem(id = "f", itemType = ItemType.FOLDER)
        val mailApp = member("m", "com.example.mail")
        val game = member("g", "com.example.game")
        assertTrue(CalmMode.showsItem(chosen, folder, own) { listOf(game, mailApp) })
        assertFalse(CalmMode.showsItem(chosen, folder, own) { listOf(game) })
        assertTrue(CalmMode.showsItem(chosen, folder, own) { emptyList() })
        assertFalse(CalmMode.showsItem(chosen, game, own) { emptyList() })
        assertTrue(CalmMode.showsItem(chosen, LauncherItem(id = "w", itemType = ItemType.WIDGET), own) { emptyList() })
        val shortcut = LauncherItem(
            id = "s", itemType = ItemType.SHORTCUT, packageName = "com.example.mail", shortcutId = "compose"
        )
        assertTrue(CalmMode.showsItem(chosen, shortcut, own) { emptyList() })
        assertTrue(CalmMode.showsItem(null, game, own) { emptyList() })
    }
}
