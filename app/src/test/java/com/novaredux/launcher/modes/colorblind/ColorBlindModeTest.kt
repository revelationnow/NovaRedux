package com.novaredux.launcher.modes.colorblind

import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.MorePrefs
import com.novaredux.launcher.modes.ModeLayer
import com.novaredux.launcher.modes.WindowFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

// Color blind mode (#39): a correction filter, under any grey.
class ColorBlindModeTest {

    private fun blind(filter: Int) =
        LauncherPrefs(more = MorePrefs(modeColorBlind = true, modeColorBlindFilter = filter))

    @Test
    fun `each of Android's filters is its correction`() {
        assertEquals(WindowFilter.DEUTAN, ModeLayer.look(blind(12))?.filter)
        assertEquals(WindowFilter.PROTAN, ModeLayer.look(blind(11))?.filter)
        assertEquals(WindowFilter.TRITAN, ModeLayer.look(blind(13))?.filter)
        assertNull(ModeLayer.look(LauncherPrefs()))
        assertEquals(LauncherPrefs(), ModeLayer.applied(LauncherPrefs()))
    }

    @Test
    fun `grey goes over it`() {
        val both = blind(12).copy(modeCalm = true, modeCalmGrey = true)
        assertEquals(WindowFilter.GREY, ModeLayer.look(both)?.filter)
    }

    // White, black and greys stay as they are; colors move.
    @Test
    fun `a correction keeps greys and moves colors`() {
        Daltonize.Kind.entries.forEach { kind ->
            val m = Daltonize.matrix(kind)
            for (row in 0..2) {
                val sum = m[row * 5] + m[row * 5 + 1] + m[row * 5 + 2]
                assertTrue("$kind row $row sums to $sum", abs(sum - 1f) < 0.01f)
            }
            assertEquals(1f, m[18])
            val moved = (0..2).sumOf { row ->
                (0..2).sumOf { col -> abs(m[row * 5 + col] - if (row == col) 1f else 0f).toDouble() }
            }
            assertTrue("$kind moves no color", moved > 0.1)
        }
    }
}
