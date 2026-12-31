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
    fun `letters by the finger spread apart, in order and within the wave`() {
        assertEquals(0f, WaveMath.spread(0f, 130f), 0.0001f)
        assertEquals(0f, WaveMath.spread(130f, 130f), 0.0001f)
        assertEquals(0f, WaveMath.spread(400f, 130f), 0.0001f)
        assertEquals(-WaveMath.spread(20f, 130f), WaveMath.spread(-20f, 130f), 0.0001f)
        // Letters 20 apart are over 30 apart right by the finger.
        assertTrue(20f + WaveMath.spread(20f, 130f) > 30f)
        var last = -1f
        for (distance in 0..200) {
            val at = distance + WaveMath.spread(distance.toFloat(), 130f)
            assertTrue("out of order at $distance", at > last)
            last = at
        }
    }

    @Test
    fun `a value eases there the same at any frame rate, and arrives`() {
        val once = WaveMath.ease(0f, 100f, 32L, 60f)
        val twice = WaveMath.ease(WaveMath.ease(0f, 100f, 16L, 60f), 100f, 16L, 60f)
        assertEquals(once, twice, 0.01f)
        assertEquals(100f, WaveMath.ease(0f, 100f, 16L, 0f), 0f)
        var value = 0f
        repeat(100) { value = WaveMath.ease(value, 100f, 16L, 60f) }
        assertEquals(100f, value, 0f)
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
