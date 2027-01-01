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
        assertEquals(listOf(3), MinimalWidgets.parse(MinimalWidgets.kept(raw) { id, _ -> id == 3 }).map { it.id })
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
