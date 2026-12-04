package com.novaredux.launcher.modes.elderly

import com.novaredux.launcher.data.LauncherPrefs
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

// Elderly mode (#38): bigger and clearer while on, as it was once off.
class ElderlyModeTest {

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
        val held = ModeLayer.applied(mine.copy(modeElderly = true))
        assertEquals(ElderlyMode.ICONS, held.iconScale)
        assertEquals(2f, held.dockIconScale)
        assertEquals(ElderlyMode.LABEL_SIZE, held.labelSize)
        assertFalse(held.labelSingleLine)
        assertNull(LabelConfig.parse(held.labelConfig).drawer.size)
        assertEquals(ElderlyMode.DRAWER_COLUMNS, held.drawerColumns)
        assertEquals(mine, ModeLayer.applied(mine))
    }

    @Test
    fun `the home screen is locked unless the option is off`() {
        assertTrue(ModeLayer.applied(mine.copy(modeElderly = true)).desktopLocked)
        assertFalse(ModeLayer.applied(mine.copy(modeElderly = true, modeElderlyLock = false)).desktopLocked)
    }

    @Test
    fun `a plain screen, or the wallpaper with shadowed labels`() {
        val plain = mine.copy(modeElderly = true)
        assertEquals(WindowLook(WHITE, null, BLACK), ModeLayer.look(plain))
        assertEquals(ThemeMode.LIGHT, ModeLayer.applied(plain).themeMode)
        assertEquals(WindowLook(BLACK, null, WHITE), ModeLayer.look(plain.copy(modeElderlyDark = true)))
        val wallpaper = plain.copy(modeElderlyWallpaper = true)
        assertNull(ModeLayer.look(wallpaper))
        assertTrue(ModeLayer.applied(wallpaper).labelShadow)
        assertEquals(ThemeMode.SYSTEM, ModeLayer.applied(wallpaper).themeMode)
    }

    @Test
    fun `Calm mode's grey goes over the plain screen`() {
        val both = mine.copy(modeElderly = true, modeCalm = true, modeCalmGrey = true)
        assertEquals(WindowLook(WHITE, WindowFilter.GREY, BLACK), ModeLayer.look(both))
    }

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLACK = 0xFF000000.toInt()
    }
}
