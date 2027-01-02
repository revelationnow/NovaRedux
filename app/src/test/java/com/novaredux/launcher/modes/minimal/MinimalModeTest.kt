package com.novaredux.launcher.modes.minimal

import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.MorePrefs
import com.novaredux.launcher.modes.ModeLayer
import com.novaredux.launcher.modes.minimal.MinimalWidgets.Entry
import com.novaredux.launcher.ui.IndicatorStyle
import com.novaredux.launcher.ui.SearchBarConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Minimal mode (#40): what the list takes the place of is held away, its
// clock is there from the start, and its widgets are kept as a short list.
class MinimalModeTest {

    @Test
    fun `it starts with its clock, as Niagara does`() {
        assertTrue(MorePrefs().modeMinimalClock)
    }

    @Test
    fun `the dock, home bar, page dots and feed go while it is on`() {
        val mine = LauncherPrefs(dockEnabled = true, feedEnabled = true, pageIndicatorStyle = IndicatorStyle.DOTS)
        val held = ModeLayer.applied(mine.copy(more = MorePrefs(modeMinimal = true)))
        assertFalse(held.dockEnabled)
        assertFalse(held.feedEnabled)
        assertEquals(IndicatorStyle.NONE, held.pageIndicatorStyle)
        assertEquals("NONE", SearchBarConfig.decode(held.searchBarConfig).desktop.placement)
        assertEquals(mine, ModeLayer.applied(mine))
    }

    // A backup loaded where its ids mean nothing: each keeps its place.
    @Test
    fun `restored widgets not bound here wait in their places`() {
        val raw = "7:a/.A,9:b/.B,11:a/.A"
        assertEquals("7:a/.A,-2:b/.B,-3:a/.A", MinimalWidgets.restored(raw) { id, _ -> id == 7 })
        val none = MinimalWidgets.restored(raw) { _, _ -> false }
        assertEquals("-1:a/.A,-2:b/.B,-3:a/.A", none)
        assertEquals(none, MinimalWidgets.restored(none) { _, _ -> true })
        assertEquals(3, MinimalWidgets.waiting(none))
        assertEquals(0, MinimalWidgets.waiting(raw))
        assertEquals(listOf(-1, -2, -3), MinimalWidgets.parse(none).map { it.id })
    }

    @Test
    fun `a widget bound anew takes the place of one of its kind that waits`() {
        val raw = "-1:a/.A,-2:b/.B,-3:a/.A"
        assertEquals("-1:a/.A,20:b/.B,-3:a/.A", MinimalWidgets.filled(raw, "b/.B", 20))
        assertEquals("21:a/.A,-2:b/.B,-3:a/.A", MinimalWidgets.filled(raw, "a/.A", 21))
        assertEquals(null, MinimalWidgets.filled(raw, "c/.C", 22))
        assertEquals(null, MinimalWidgets.filled("5:a/.A", "a/.A", 22))
    }

    @Test
    fun `a widget whose id is gone waits under an id none has`() {
        assertEquals("-1:a,8:b", MinimalWidgets.waits("7:a,8:b", 7))
        assertEquals("-2:a,-3:b", MinimalWidgets.waits("-2:a,8:b", 8))
        assertEquals("7:a", MinimalWidgets.waits("7:a", 9))
    }

    @Test
    fun `widgets are kept in order, up to four, the oldest going first`() {
        var raw = ""
        for (id in 1..5) {
            val (next, dropped) = MinimalWidgets.added(raw, Entry(id, "p/.W$id"))
            raw = next
            assertEquals(if (id == 5) listOf(Entry(1, "p/.W1")) else emptyList<Entry>(), dropped)
        }
        assertEquals(listOf(2, 3, 4, 5), MinimalWidgets.parse(raw).map { it.id })
        assertEquals(listOf(2, 4, 5), MinimalWidgets.parse(MinimalWidgets.removed(raw, 3)).map { it.id })
        assertEquals(emptyList<Entry>(), MinimalWidgets.parse("x,0:a,"))
    }

    @Test
    fun `a widget bound anew keeps its place`() {
        assertEquals("1:a,8:b,3:c", MinimalWidgets.rebound("1:a,2:b,3:c", 2, 8))
        assertEquals("1:a", MinimalWidgets.rebound("1:a", 2, 8))
    }

    @Test
    fun `a widget moves one place at a time, and not past the ends`() {
        val raw = "1:a,2:b,3:c"
        assertEquals("2:b,1:a,3:c", MinimalWidgets.moved(raw, 1, 1))
        assertEquals("1:a,3:c,2:b", MinimalWidgets.moved(raw, 3, -1))
        assertEquals(raw, MinimalWidgets.moved(raw, 1, -1))
        assertEquals(raw, MinimalWidgets.moved(raw, 3, 1))
        assertEquals(raw, MinimalWidgets.moved(raw, 9, 1))
    }
}
