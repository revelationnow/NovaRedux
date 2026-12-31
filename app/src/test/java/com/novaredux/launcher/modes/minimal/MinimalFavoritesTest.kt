package com.novaredux.launcher.modes.minimal

import com.novaredux.launcher.data.LaunchableApp
import org.junit.Assert.assertEquals
import org.junit.Test

// Minimal mode's favorites (#40): their order is the user's, and an app
// that isn't installed or doesn't show keeps its place in it.
class MinimalFavoritesTest {

    private fun app(name: String) = LaunchableApp(name, "Main", name, 0L)

    private fun raw(vararg names: String) = MinimalFavorites.encode(names.map { MinimalFavorites.key(app(it)) })

    private fun key(name: String) = MinimalFavorites.key(app(name))

    @Test
    fun `they show in their own order, those installed`() {
        val shown = MinimalFavorites.among(raw("c", "gone", "a"), listOf(app("a"), app("b"), app("c")))
        assertEquals(listOf("c", "a"), shown.map { it.packageName })
        assertEquals(emptyList<LaunchableApp>(), MinimalFavorites.among("", listOf(app("a"))))
    }

    @Test
    fun `an app goes in at the end and comes out again`() {
        val added = MinimalFavorites.toggled(raw("a"), key("b"))
        assertEquals(raw("a", "b"), added)
        assertEquals(raw("b"), MinimalFavorites.toggled(added, key("a")))
    }

    @Test
    fun `a move steps over what doesn't show, and stops at the ends`() {
        val all = raw("a", "gone", "b")
        val showing = listOf(key("a"), key("b"))
        assertEquals(raw("b", "gone", "a"), MinimalFavorites.moved(all, key("a"), 1, showing))
        assertEquals(all, MinimalFavorites.moved(all, key("a"), -1, showing))
        assertEquals(all, MinimalFavorites.moved(all, key("b"), 1, showing))
    }

    @Test
    fun `recent apps leave out the favorites, up to as many as wanted`() {
        val recent = listOf("a", "b", "c", "d").map(::app)
        val others = MinimalFavorites.others(recent, listOf(app("b")), 2)
        assertEquals(listOf("a", "c"), others.map { it.packageName })
        assertEquals(emptyList<LaunchableApp>(), MinimalFavorites.others(recent, emptyList(), 0))
    }

    @Test
    fun `a checklist keeps the order and what it didn't list`() {
        val listed = listOf("a", "b", "c", "d").map(::key)
        val answer = MinimalFavorites.chosen(raw("c", "gone", "a"), listed, setOf(key("b"), key("c"), key("d")))
        assertEquals(raw("c", "gone", "b", "d"), answer)
    }
}
