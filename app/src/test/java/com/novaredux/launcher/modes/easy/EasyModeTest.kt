package com.novaredux.launcher.modes.easy

import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.MorePrefs
import com.novaredux.launcher.modes.ModeLayer
import com.novaredux.launcher.modes.WindowFilter
import com.novaredux.launcher.modes.WindowLook
import com.novaredux.launcher.ui.LabelConfig
import com.novaredux.launcher.ui.LabelOverride
import com.novaredux.launcher.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Easy mode (#38): bigger and clearer while on, as it was once off.
class EasyModeTest {

    private val mine = LauncherPrefs(
        iconScale = 0.9f,
        dockIconScale = 1.6f,
        labelSize = 11,
        labelSingleLine = true,
        labelConfig = LabelConfig(drawer = LabelOverride(size = 10, singleLine = true)).encode(),
        drawerColumns = 6,
        desktopLocked = false,
        themeMode = ThemeMode.SYSTEM
    )

    @Test
    fun `icons, labels and the drawer grow, and come back`() {
        val held = ModeLayer.applied(mine.easy())
        assertEquals(EasyMode.ICONS, held.iconScale)
        assertEquals(2f, held.dockIconScale)
        assertEquals(EasyMode.LABEL_SIZE, held.labelSize)
        assertFalse(held.labelSingleLine)
        assertNull(LabelConfig.parse(held.labelConfig).drawer.size)
        assertEquals(EasyMode.DRAWER_COLUMNS, held.drawerColumns)
        assertEquals(mine, ModeLayer.applied(mine))
    }

    @Test
    fun `the home screen is locked unless the option is off`() {
        assertTrue(ModeLayer.applied(mine.easy()).desktopLocked)
        val unlocked = mine.easy(MorePrefs(modeEasy = true, modeEasyLock = false))
        assertFalse(ModeLayer.applied(unlocked).desktopLocked)
    }

    @Test
    fun `a plain screen, or the wallpaper with shadowed labels`() {
        val plain = mine.easy()
        assertEquals(WindowLook(WHITE, null, BLACK), ModeLayer.look(plain))
        assertEquals(ThemeMode.LIGHT, ModeLayer.applied(plain).themeMode)
        val dark = plain.easy(MorePrefs(modeEasy = true, modeEasyDark = true))
        assertEquals(WindowLook(BLACK, null, WHITE), ModeLayer.look(dark))
        val wallpaper = plain.easy(MorePrefs(modeEasy = true, modeEasyWallpaper = true))
        assertNull(ModeLayer.look(wallpaper))
        assertTrue(ModeLayer.applied(wallpaper).labelShadow)
        assertEquals(ThemeMode.SYSTEM, ModeLayer.applied(wallpaper).themeMode)
    }

    @Test
    fun `Calm mode's grey goes over the plain screen`() {
        val both = mine.easy().copy(modeCalm = true, modeCalmGrey = true)
        assertEquals(WindowLook(WHITE, WindowFilter.GREY, BLACK), ModeLayer.look(both))
    }

    private fun LauncherPrefs.easy(more: MorePrefs = MorePrefs(modeEasy = true)) = copy(more = more)

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLACK = 0xFF000000.toInt()
    }
}
