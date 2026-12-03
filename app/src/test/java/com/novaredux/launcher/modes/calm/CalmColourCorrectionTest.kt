package com.novaredux.launcher.modes.calm

import com.novaredux.launcher.modes.calm.CalmColourCorrection.Before
import com.novaredux.launcher.modes.calm.CalmColourCorrection.ENABLED
import com.novaredux.launcher.modes.calm.CalmColourCorrection.FILTER
import com.novaredux.launcher.modes.calm.CalmColourCorrection.GREYSCALE
import com.novaredux.launcher.modes.calm.CalmGreyscale.Way
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Calm mode's Grey screen through color correction (#37): what the phone
// had is put back, unless someone changed it while Grey screen was on.
class CalmColourCorrectionTest {

    private class Settings(vararg values: Pair<String, String>) : CalmColourCorrection.Store {
        val map = mutableMapOf(*values)
        override fun get(name: String): String? = map[name]
        override fun put(name: String, value: String?) {
            if (value == null) map.remove(name) else map[name] = value
        }
    }

    private class Kept : CalmColourCorrection.Kept {
        var before: Before? = null
        override fun load(): Before? = before
        override fun save(before: Before?) {
            this.before = before
        }
    }

    // Deuteranomaly, Android's first filter: someone who uses color
    // correction for their eyes.
    private val deuteranomaly = arrayOf(ENABLED to "1", FILTER to "12")

    @Test
    fun `on, the phone is grey, and off, it is as it was`() {
        val settings = Settings(*deuteranomaly)
        val kept = Kept()
        CalmColourCorrection.turnOn(settings, kept)
        assertTrue(CalmColourCorrection.isGrey(settings))
        assertEquals(Before("1", "12"), kept.before)
        CalmColourCorrection.turnOff(settings, kept)
        assertEquals(mapOf(*deuteranomaly), settings.map)
        assertNull(kept.before)
    }

    @Test
    fun `settings the phone never had are left out again`() {
        val settings = Settings()
        val kept = Kept()
        CalmColourCorrection.turnOn(settings, kept)
        assertEquals(mapOf(ENABLED to "1", FILTER to GREYSCALE), settings.map)
        CalmColourCorrection.turnOff(settings, kept)
        assertEquals(mapOf(ENABLED to "0"), settings.map)
    }

    @Test
    fun `a change made while grey stays`() {
        val settings = Settings(*deuteranomaly)
        val kept = Kept()
        CalmColourCorrection.turnOn(settings, kept)
        settings.put(ENABLED, "0")
        CalmColourCorrection.turnOff(settings, kept)
        assertEquals("0", settings.get(ENABLED))
        assertEquals(GREYSCALE, settings.get(FILTER))
        assertNull(kept.before)
    }

    @Test
    fun `turned on again after a restart, the first before is kept`() {
        val settings = Settings(*deuteranomaly)
        val kept = Kept()
        CalmColourCorrection.turnOn(settings, kept)
        CalmColourCorrection.turnOn(settings, kept)
        assertEquals(Before("1", "12"), kept.before)
        // Changed by hand in between, what is there now is what comes back.
        settings.put(FILTER, "11")
        CalmColourCorrection.turnOn(settings, kept)
        assertEquals(Before("1", "11"), kept.before)
    }

    @Test
    fun `off with nothing kept leaves the settings alone`() {
        val settings = Settings(ENABLED to "1", FILTER to GREYSCALE)
        CalmColourCorrection.turnOff(settings, Kept())
        assertTrue(CalmColourCorrection.isGrey(settings))
        assertFalse(CalmColourCorrection.isGrey(Settings(*deuteranomaly)))
    }

    @Test
    fun `color correction comes before the Android mode`() {
        assertEquals(Way.COLOR_CORRECTION, CalmGreyscale.way(colorCorrection = true, mode = true))
        assertEquals(Way.COLOR_CORRECTION, CalmGreyscale.way(colorCorrection = true, mode = false))
        assertEquals(Way.ANDROID_MODE, CalmGreyscale.way(colorCorrection = false, mode = true))
        assertEquals(Way.NONE, CalmGreyscale.way(colorCorrection = false, mode = false))
    }
}
