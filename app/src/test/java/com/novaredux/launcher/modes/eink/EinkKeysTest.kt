package com.novaredux.launcher.modes.eink

import android.view.KeyEvent
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.PageTurner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// E-ink mode's page keys (#28).
class EinkKeysTest {

    private val on = LauncherPrefs(modeEink = true, modeEinkPageKeys = true)
    private val turns = mutableListOf<Boolean>()
    private val pages = PageTurner { forward -> turns += forward; true }

    // A press and its release: whether each was kept from the system.
    private fun press(keyCode: Int, prefs: LauncherPrefs = on, turner: PageTurner = pages): Pair<Boolean, Boolean> =
        EinkKeys.handle(keyCode, KeyEvent.ACTION_DOWN, 0, prefs, turner) to
            EinkKeys.handle(keyCode, KeyEvent.ACTION_UP, 0, prefs, turner)

    @Test
    fun `volume down and page down go a page on, volume up and page up a page back`() {
        assertEquals(true to true, press(KeyEvent.KEYCODE_VOLUME_DOWN))
        assertEquals(true to true, press(KeyEvent.KEYCODE_PAGE_DOWN))
        assertEquals(true to true, press(KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(true to true, press(KeyEvent.KEYCODE_PAGE_UP))
        assertEquals(listOf(true, true, false, false), turns)
    }

    @Test
    fun `without the mode or the option the keys stay the system's`() {
        assertEquals(false to false, press(KeyEvent.KEYCODE_VOLUME_DOWN, LauncherPrefs(modeEinkPageKeys = true)))
        assertEquals(false to false, press(KeyEvent.KEYCODE_VOLUME_DOWN, LauncherPrefs(modeEink = true)))
        assertEquals(emptyList<Boolean>(), turns)
    }

    // A folder or search open: the volume changes as ever.
    @Test
    fun `a key with nothing to turn changes the volume`() {
        assertEquals(false to false, press(KeyEvent.KEYCODE_VOLUME_DOWN, turner = { false }))
    }

    @Test
    fun `a key held down turns one page`() {
        assertTrue(EinkKeys.handle(KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.ACTION_DOWN, 0, on, pages))
        assertTrue(EinkKeys.handle(KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.ACTION_DOWN, 1, on, pages))
        assertTrue(EinkKeys.handle(KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.ACTION_DOWN, 2, on, pages))
        assertTrue(EinkKeys.handle(KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.ACTION_UP, 0, on, pages))
        assertEquals(listOf(true), turns)
    }

    @Test
    fun `other keys pass`() {
        assertFalse(EinkKeys.handle(KeyEvent.KEYCODE_BACK, KeyEvent.ACTION_DOWN, 0, on, pages))
        assertFalse(EinkKeys.handle(KeyEvent.KEYCODE_BACK, KeyEvent.ACTION_UP, 0, on, pages))
        assertEquals(emptyList<Boolean>(), turns)
    }
}
