package com.novaredux.launcher.modes.minimal

import com.novaredux.launcher.data.MorePrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Minimal mode's automatic colours (#40): dark on a light background, white
// on a dark one, whatever it is made of.
class MinimalLookTest {

    private fun light(more: MorePrefs) = MinimalLook.ownLight(more, more.modeMinimalBackground)

    @Test
    fun `colours read as the colour sheet writes them`() {
        assertEquals(0xFF102030.toInt(), MinimalLook.parse("#102030", 0))
        assertEquals(0x80102030.toInt(), MinimalLook.parse("#80102030", 0))
        assertEquals(7, MinimalLook.parse("", 7))
        assertEquals(7, MinimalLook.parse("#12", 7))
        assertEquals(7, MinimalLook.parse("blue", 7))
    }

    @Test
    fun `luminance runs from black to white`() {
        assertEquals(0.0, MinimalLook.luminance(0xFF000000.toInt()), 1e-6)
        assertEquals(1.0, MinimalLook.luminance(0xFFFFFFFF.toInt()), 1e-6)
    }

    @Test
    fun `its own background says whether it is light`() {
        assertNull(light(MorePrefs()))
        val color = MorePrefs(modeMinimalBackground = MinimalBackground.COLOR)
        assertEquals(false, light(color))
        assertEquals(true, light(color.copy(modeMinimalColor = "#FFF5F0E6")))
        val gradient = MorePrefs(modeMinimalBackground = MinimalBackground.GRADIENT)
        assertEquals(false, light(gradient))
        assertEquals(true, light(gradient.copy(modeMinimalColor = "#FFFFFFFF", modeMinimalColorEnd = "#FFCCDDEE")))
    }

    @Test
    fun `a light photo dimmed enough is dark`() {
        val photo = MorePrefs(
            modeMinimalBackground = MinimalBackground.PHOTO, modeMinimalPhoto = MinimalLook.photoStamp(12L, 0.6)
        )
        assertEquals("12", MinimalLook.photoFile(photo.modeMinimalPhoto))
        assertTrue(light(photo) == true)
        assertFalse(light(photo.copy(modeMinimalDim = 60)) == true)
    }
}
