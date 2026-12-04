package com.novaredux.launcher.modes.elderly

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
        val held = ModeLayer.applied(mine.elderly())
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
        assertTrue(ModeLayer.applied(mine.elderly()).desktopLocked)
        val unlocked = mine.elderly(MorePrefs(modeElderly = true, modeElderlyLock = false))
        assertFalse(ModeLayer.applied(unlocked).desktopLocked)
    }

    @Test
    fun `a plain screen, or the wallpaper with shadowed labels`() {
        val plain = mine.elderly()
        assertEquals(WindowLook(WHITE, null, BLACK), ModeLayer.look(plain))
        assertEquals(ThemeMode.LIGHT, ModeLayer.applied(plain).themeMode)
        val dark = plain.elderly(MorePrefs(modeElderly = true, modeElderlyDark = true))
        assertEquals(WindowLook(BLACK, null, WHITE), ModeLayer.look(dark))
        val wallpaper = plain.elderly(MorePrefs(modeElderly = true, modeElderlyWallpaper = true))
        assertNull(ModeLayer.look(wallpaper))
        assertTrue(ModeLayer.applied(wallpaper).labelShadow)
        assertEquals(ThemeMode.SYSTEM, ModeLayer.applied(wallpaper).themeMode)
    }

    @Test
    fun `Calm mode's grey goes over the plain screen`() {
        val both = mine.elderly().copy(modeCalm = true, modeCalmGrey = true)
        assertEquals(WindowLook(WHITE, WindowFilter.GREY, BLACK), ModeLayer.look(both))
    }

    private fun LauncherPrefs.elderly(more: MorePrefs = MorePrefs(modeElderly = true)) = copy(more = more)

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLACK = 0xFF000000.toInt()
    }
}
