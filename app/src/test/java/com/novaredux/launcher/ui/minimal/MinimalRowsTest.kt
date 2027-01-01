package com.novaredux.launcher.ui.minimal

import org.junit.Assert.assertEquals
import org.junit.Test

// Where Minimal mode's rows are (#40): two favorites of 50 px, a title of 40,
// a recent app, the clear space, then every app.
class MinimalRowsTest {

    private val rows = MinimalRows(
        listOf(
            MinimalRows.Run(2, 50), MinimalRows.Run(1, 40), MinimalRows.Run(1, 50),
            MinimalRows.Run(1, 300), MinimalRows.Run(10, 50)
        ),
        apps = 5
    )

    @Test
    fun `each row starts where the ones before it end`() {
        assertEquals(listOf(0, 50, 100, 140, 190, 490, 540), (0..6).map(rows::start))
        assertEquals(990, rows.length)
    }

    @Test
    fun `a place falls on the row that covers it`() {
        assertEquals(listOf(0, 1, 2, 3, 4, 4, 5, 6), listOf(49, 50, 139, 140, 190, 489, 490, 540).map(rows::at))
    }

    @Test
    fun `past either end is the first or last row`() {
        assertEquals(0, rows.at(-20))
        assertEquals(14, rows.at(5000))
        assertEquals(rows.length, rows.start(99))
    }

    @Test
    fun `runs of nothing are passed over`() {
        val bare = MinimalRows(listOf(MinimalRows.Run(0, 50), MinimalRows.Run(0, 0), MinimalRows.Run(3, 50)), apps = 0)
        assertEquals(1, bare.at(60))
        assertEquals(50, bare.start(1))
        assertEquals(0, MinimalRows(emptyList(), 0).at(10))
    }
}
