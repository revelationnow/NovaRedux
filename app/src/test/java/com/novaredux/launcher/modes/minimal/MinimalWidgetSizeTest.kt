package com.novaredux.launcher.modes.minimal

import org.junit.Assert.assertEquals
import org.junit.Test

// Minimal mode's automatic widget height (#40).
class MinimalWidgetSizeTest {

    @Test
    fun `a widget gets the rows it is made for, not its least height`() {
        assertEquals(220, MinimalWidgetSize.auto(leastDp = 110, rows = 2, upright = true, screenDp = 900))
        assertEquals(338, MinimalWidgetSize.auto(leastDp = 180, rows = 3, upright = true, screenDp = 1100))
        assertEquals(102, MinimalWidgetSize.auto(leastDp = 40, rows = 1, upright = true, screenDp = 900))
    }

    @Test
    fun `one that doesn't say keeps its least height, within reason`() {
        assertEquals(150, MinimalWidgetSize.auto(leastDp = 150, rows = 0, upright = true, screenDp = 900))
        assertEquals(72, MinimalWidgetSize.auto(leastDp = 0, rows = 0, upright = true, screenDp = 900))
    }

    @Test
    fun `the names keep most of the screen`() {
        assertEquals(300, MinimalWidgetSize.auto(leastDp = 110, rows = 5, upright = true, screenDp = 900))
        assertEquals(117, MinimalWidgetSize.auto(leastDp = 110, rows = 2, upright = false, screenDp = 411))
    }
}
