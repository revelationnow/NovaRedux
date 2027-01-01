package com.novaredux.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

// What the orphan sweep keeps: a widget missing here is deleted the next
// time home is made, as Minimal mode's were.
class ReferencedWidgetsTest {

    @Test
    fun `Minimal mode's widgets and the search bar's are in use`() {
        val prefs = LauncherPrefs(
            searchBarWidgetId = 5, more = MorePrefs(modeMinimalWidgets = "7:com.example/.Clock,9:com.other/.Notes")
        )
        assertEquals(setOf(5, 7, 9), ReferencedWidgets.ids(LauncherModel(), prefs))
    }

    @Test
    fun `with no widgets anywhere none are`() {
        assertEquals(emptySet<Int>(), ReferencedWidgets.ids(LauncherModel(), LauncherPrefs()))
    }
}
