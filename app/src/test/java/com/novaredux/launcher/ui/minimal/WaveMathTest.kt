package com.novaredux.launcher.ui.minimal

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Minimal mode's wave alphabet (#40): where the letters rest, how a finger
// swells them, and which one it is on.
class WaveMathTest {

    @Test
    fun `letters share the room evenly when it is short`() {
        // 4 letters in 100 px: 25 apart, each in the middle of its share.
        assertArrayEquals(floatArrayOf(12.5f, 37.5f, 62.5f, 87.5f), WaveMath.centers(4, 0f, 100f, 40f), 0.001f)
    }

    @Test
    fun `a short alphabet sits in the middle, at most so far apart`() {
        // 3 letters at most 20 apart in 200 px: a 60 px column, centred.
        assertArrayEquals(floatArrayOf(80f, 100f, 120f), WaveMath.centers(3, 0f, 200f, 20f), 0.001f)
        // Padding moves the room, not the spacing.
        assertArrayEquals(floatArrayOf(90f, 110f, 130f), WaveMath.centers(3, 20f, 200f, 20f), 0.001f)
        assertEquals(0, WaveMath.centers(0, 0f, 200f, 20f).size)
    }

    @Test
    fun `the swell is whole under the finger and gone at the wave's reach`() {
        assertEquals(1f, WaveMath.swell(0f, 96f), 0.0001f)
        assertEquals(0.5f, WaveMath.swell(48f, 96f), 0.0001f)
        assertEquals(0f, WaveMath.swell(96f, 96f), 0.0001f)
        assertEquals(0f, WaveMath.swell(400f, 96f), 0.0001f)
        assertEquals(0f, WaveMath.swell(0f, 0f), 0.0001f)
        // The same above and below the finger.
        assertEquals(WaveMath.swell(30f, 96f), WaveMath.swell(-30f, 96f), 0.0001f)
    }

    @Test
    fun `the swell falls away steadily from the finger`() {
        var last = 2f
        for (step in 0..96) {
            val swell = WaveMath.swell(step.toFloat(), 96f)
            assertTrue("rose at $step", swell <= last)
            last = swell
        }
    }

    @Test
    fun `the finger is on the nearest letter, or an end past it`() {
        val centers = floatArrayOf(10f, 30f, 50f)
        assertEquals(0, WaveMath.nearest(centers, -100f))
        assertEquals(0, WaveMath.nearest(centers, 19f))
        assertEquals(1, WaveMath.nearest(centers, 21f))
        assertEquals(2, WaveMath.nearest(centers, 49f))
        assertEquals(2, WaveMath.nearest(centers, 900f))
        assertEquals(-1, WaveMath.nearest(FloatArray(0), 5f))
    }
}
