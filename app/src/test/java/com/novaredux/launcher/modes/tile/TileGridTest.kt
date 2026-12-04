package com.novaredux.launcher.modes.tile

import com.novaredux.launcher.modes.tile.TileGrid.Place
import com.novaredux.launcher.modes.tile.TileGrid.Size
import org.junit.Assert.assertEquals
import org.junit.Test

// Start's packing (#41): reading order, first fit, mediums on half rows,
// wides on whole ones, smalls in the gaps.
class TileGridTest {

    @Test
    fun `mediums pair up, a wide takes a row, smalls fill gaps`() {
        val places = TileGrid.pack(
            listOf(Size.MEDIUM, Size.SMALL, Size.SMALL, Size.SMALL, Size.SMALL, Size.WIDE, Size.MEDIUM, Size.SMALL)
        )
        assertEquals(
            listOf(
                Place(0, 0), Place(2, 0), Place(3, 0), Place(2, 1), Place(3, 1),
                Place(0, 2), Place(0, 4), Place(2, 4)
            ),
            places
        )
    }

    @Test
    fun `sizes are stored for tiles other than medium`() {
        var raw = TileGrid.withSize("", "a", Size.WIDE)
        raw = TileGrid.withSize(raw, "b", Size.SMALL)
        raw = TileGrid.withSize(raw, "a", Size.MEDIUM)
        assertEquals(mapOf("b" to Size.SMALL), TileGrid.sizes(raw))
        assertEquals(emptyMap<String, Size>(), TileGrid.sizes("x:Q,:S,"))
    }
}
