package com.novaredux.launcher.modes

import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.MorePrefs
import com.novaredux.launcher.modes.ColorCorrection.Before
import com.novaredux.launcher.modes.ColorCorrection.ENABLED
import com.novaredux.launcher.modes.ColorCorrection.FILTER
import com.novaredux.launcher.modes.ColorCorrection.GREYSCALE
import com.novaredux.launcher.modes.calm.CalmGreyscale.Way
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The modes through Android's color correction (#37, #39): what the phone
// had is put back, unless someone changed it while a mode's filter was on.
class ColorCorrectionTest {

    private class Settings(vararg values: Pair<String, String>) : ColorCorrection.Store {
        val map = mutableMapOf(*values)
        override fun get(name: String): String? = map[name]
        override fun put(name: String, value: String?) {
            if (value == null) map.remove(name) else map[name] = value
        }
    }

    private class Kept : ColorCorrection.Kept {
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
        ColorCorrection.turnOn(settings, kept, GREYSCALE)
        assertTrue(ColorCorrection.isOurs(settings, GREYSCALE))
        assertEquals(Before("1", "12", GREYSCALE), kept.before)
        ColorCorrection.turnOff(settings, kept)
        assertEquals(mapOf(*deuteranomaly), settings.map)
        assertNull(kept.before)
    }

    @Test
    fun `settings the phone never had are left out again`() {
        val settings = Settings()
        val kept = Kept()
        ColorCorrection.turnOn(settings, kept, GREYSCALE)
        assertEquals(mapOf(ENABLED to "1", FILTER to GREYSCALE), settings.map)
        ColorCorrection.turnOff(settings, kept)
        assertEquals(mapOf(ENABLED to "0"), settings.map)
    }

    @Test
    fun `a change made while on stays`() {
        val settings = Settings(*deuteranomaly)
        val kept = Kept()
        ColorCorrection.turnOn(settings, kept, GREYSCALE)
        settings.put(ENABLED, "0")
        ColorCorrection.turnOff(settings, kept)
        assertEquals("0", settings.get(ENABLED))
        assertEquals(GREYSCALE, settings.get(FILTER))
        assertNull(kept.before)
    }

    @Test
    fun `turned on again after a restart, the first before is kept`() {
        val settings = Settings(*deuteranomaly)
        val kept = Kept()
        ColorCorrection.turnOn(settings, kept, GREYSCALE)
        ColorCorrection.turnOn(settings, kept, GREYSCALE)
        assertEquals(Before("1", "12", GREYSCALE), kept.before)
        // Changed by hand in between, what is there now is what comes back.
        settings.put(FILTER, "11")
        ColorCorrection.turnOn(settings, kept, GREYSCALE)
        assertEquals(Before("1", "11", GREYSCALE), kept.before)
    }

    @Test
    fun `one mode's filter after another's keeps the first before`() {
        val settings = Settings()
        val kept = Kept()
        ColorCorrection.turnOn(settings, kept, "13")
        ColorCorrection.turnOn(settings, kept, GREYSCALE)
        assertEquals(Before(null, null, GREYSCALE), kept.before)
        ColorCorrection.turnOff(settings, kept)
        assertEquals(mapOf(ENABLED to "0"), settings.map)
    }

    @Test
    fun `off with nothing kept leaves the settings alone`() {
        val settings = Settings(ENABLED to "1", FILTER to GREYSCALE)
        ColorCorrection.turnOff(settings, Kept())
        assertTrue(ColorCorrection.isOurs(settings, GREYSCALE))
        assertFalse(ColorCorrection.isOurs(Settings(*deuteranomaly), GREYSCALE))
    }

    @Test
    fun `what the modes want, only with Advanced's switch and the permission`() {
        val calm = LauncherPrefs(modeCalm = true, modeCalmGrey = true)
        val blind = MorePrefs(modeSystemColor = true, modeColorBlind = true, modeColorBlindFilter = 13)
        assertNull(ColorCorrection.wanted(calm, allowed = true))
        assertNull(ColorCorrection.wanted(calm.copy(more = MorePrefs(modeSystemColor = true)), allowed = false))
        assertEquals(GREYSCALE, ColorCorrection.wanted(calm.copy(more = MorePrefs(modeSystemColor = true)), true))
        assertEquals("13", ColorCorrection.wanted(LauncherPrefs(more = blind), allowed = true))
        assertEquals(GREYSCALE, ColorCorrection.wanted(calm.copy(more = blind), allowed = true))
        assertNull(ColorCorrection.wanted(LauncherPrefs(more = blind.copy(modeColorBlind = false)), true))
    }

    @Test
    fun `color correction comes before the Android mode`() {
        assertEquals(Way.COLOR_CORRECTION, Way.of(colorCorrection = true, mode = true))
        assertEquals(Way.COLOR_CORRECTION, Way.of(colorCorrection = true, mode = false))
        assertEquals(Way.ANDROID_MODE, Way.of(colorCorrection = false, mode = true))
        assertEquals(Way.NONE, Way.of(colorCorrection = false, mode = false))
    }
}
