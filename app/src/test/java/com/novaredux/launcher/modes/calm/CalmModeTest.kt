package com.novaredux.launcher.modes.calm

import com.novaredux.launcher.R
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
        assertEquals(LocalDateTime.of(2026, 11, 30, 17, 0), ModeLayer.nextChange(scheduled, CalmMode.clock()))
        CalmMode.clock = at(18)
        assertFalse(CalmMode.on(scheduled))
        assertTrue(ModeLayer.applied(scheduled).badges)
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
}
