package com.novaredux.launcher.modes

import com.novaredux.launcher.R
import com.novaredux.launcher.data.IconGlass
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.MorePrefs
import com.novaredux.launcher.ui.DesktopSearchBarConfig
import com.novaredux.launcher.ui.DrawerSearchBarConfig
import com.novaredux.launcher.ui.DrawerStyle
import com.novaredux.launcher.ui.LabelConfig
import com.novaredux.launcher.ui.LabelOverride
import com.novaredux.launcher.ui.NavBarButtons
import com.novaredux.launcher.ui.ScrollEffect
import com.novaredux.launcher.ui.SearchBarConfig
import com.novaredux.launcher.ui.StatusBarIcons
import com.novaredux.launcher.ui.WallpaperScrollMode
import com.novaredux.launcher.ui.WindowSearchBarConfig
import com.novaredux.launcher.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

// The modes' layer over the settings (#26) and E-ink mode's part in it (#27).
class ModeLayerTest {

    // The user's own settings, unlike what E-ink mode holds wherever it can be.
    private val mine = LauncherPrefs(
        gridRows = 7,
        iconPack = "com.example.icons",
        disableAnimations = false,
        scrollEffect = ScrollEffect.CUBE,
        drawerPageEffect = ScrollEffect.CUBE,
        drawerStyle = DrawerStyle.VERTICAL_LIST,
        pageIndicatorAutoHide = true,
        wallpaperScroll = true,
        wallpaperScrollMode = WallpaperScrollMode.ON.name,
        wallpaperZoom = true,
        blurWallpaper = true,
        labelShadow = true,
        labelConfig = LabelConfig(dock = LabelOverride(size = 14, shadow = true)).encode(),
        iconShadow = true,
        folderShadow = true,
        showScrims = true,
        drawerBgOpacity = 0.4f,
        dockBgOpacity = 0.2f,
        iconGlass = IconGlass.entries.last(),
        themedIcons = false,
        themedIconsAutogen = false,
        themeMode = ThemeMode.DARK,
        labelColor = "#FFFF0000",
        pageIndicatorColor = "#FF00FF00",
        darkStatusIcons = StatusBarIcons.LIGHT,
        navBarButtons = NavBarButtons.LIGHT,
        searchBarConfig = SearchBarConfig(
            desktop = DesktopSearchBarConfig(shadow = true, glass = "FROSTED"),
            drawer = DrawerSearchBarConfig(shadow = true),
            window = WindowSearchBarConfig(shadow = true, glass = "CLEAR")
        ).encode()
    )

    @Test
    fun `with no mode on the settings are the user's own`() {
        assertSame(mine, ModeLayer.applied(mine))
        assertNull(ModeLayer.look(mine))
        assertNull(ModeLayer.heldBy(mine, R.string.theme_mode))
    }

    @Test
    fun `E-ink mode holds its settings and leaves the rest`() {
        val on = mine.copy(modeEink = true)
        val expected = on.copy(
            disableAnimations = true,
            scrollEffect = ScrollEffect.NONE,
            drawerPageEffect = ScrollEffect.NONE,
            drawerStyle = DrawerStyle.PAGED_GRID,
            pageIndicatorAutoHide = false,
            wallpaperScroll = false,
            wallpaperScrollMode = WallpaperScrollMode.OFF.name,
            wallpaperZoom = false,
            blurWallpaper = false,
            labelShadow = false,
            labelConfig = LabelConfig(dock = LabelOverride(size = 14)).encode(),
            iconShadow = false,
            folderShadow = false,
            showScrims = false,
            drawerBgOpacity = 1f,
            dockBgOpacity = 1f,
            iconGlass = IconGlass.OFF,
            themedIcons = true,
            themedIconsAutogen = true,
            themeMode = ThemeMode.LIGHT,
            labelColor = "",
            pageIndicatorColor = "",
            darkStatusIcons = StatusBarIcons.AUTO,
            navBarButtons = NavBarButtons.AUTO,
            searchBarConfig = SearchBarConfig(
                desktop = DesktopSearchBarConfig(shadow = false, glass = "OFF", wireframe = true),
                drawer = DrawerSearchBarConfig(shadow = false, filled = false),
                window = WindowSearchBarConfig(shadow = false, glass = "OFF", wireframe = true)
            ).encode()
        )
        assertEquals(expected, ModeLayer.applied(on))
    }

    // Onboarding lays the layer over settings that already have it.
    @Test
    fun `laying the layer twice changes nothing more`() {
        val once = ModeLayer.applied(mine.copy(modeEink = true, modeEinkDark = true))
        assertEquals(once, ModeLayer.applied(once))
    }

    @Test
    fun `a held row says which mode holds it, and the mode's own switches never are`() {
        val on = mine.copy(modeEink = true)
        assertEquals(R.string.mode_held_by_eink, ModeLayer.heldBy(on, R.string.theme_mode))
        assertEquals(R.string.mode_held_by_eink, ModeLayer.heldBy(on, R.string.label_color))
        assertNull(ModeLayer.heldBy(on, R.string.mode_eink))
        assertNull(ModeLayer.heldBy(on, R.string.mode_eink_dark))
        assertNull(ModeLayer.heldBy(on, R.string.mode_eink_wallpaper))
    }

    @Test
    fun `Scrolling drawer keeps the drawer's own style`() {
        val scrolling = mine.copy(modeEink = true, modeEinkScrollDrawer = true)
        assertEquals(DrawerStyle.VERTICAL_LIST, ModeLayer.applied(scrolling).drawerStyle)
        assertNull(ModeLayer.heldBy(scrolling, R.string.drawer_style))
        assertEquals(DrawerStyle.PAGED_GRID, ModeLayer.applied(mine.copy(modeEink = true)).drawerStyle)
        assertEquals(R.string.mode_held_by_eink, ModeLayer.heldBy(mine.copy(modeEink = true), R.string.drawer_style))
    }

    @Test
    fun `paper is black on white, and White on black is ink`() {
        val paper = ModeLayer.look(mine.copy(modeEink = true))
        assertEquals(WindowLook(WHITE, WindowFilter.INK, BLACK), paper)
        val ink = mine.copy(modeEink = true, modeEinkDark = true)
        assertEquals(WindowLook(BLACK, WindowFilter.INK, WHITE), ModeLayer.look(ink))
        assertEquals(ThemeMode.DARK, ModeLayer.applied(ink).themeMode)
    }

    @Test
    fun `Keep the wallpaper keeps the wallpaper and the colours`() {
        val look = ModeLayer.look(mine.copy(modeEink = true, modeEinkWallpaper = true))
        assertEquals(WindowLook(null, WindowFilter.INK, BLACK), look)
    }

    @Test
    fun `Show color leaves the icons and colours, and the rest held`() {
        val color = mine.copy(modeEink = true, more = MorePrefs(modeEinkColor = true))
        val grey = ModeLayer.applied(mine.copy(modeEink = true))
        val expected = grey.copy(themedIcons = false, themedIconsAutogen = false, more = color.more)
        assertEquals(expected, ModeLayer.applied(color))
        assertEquals(WindowLook(WHITE, null, BLACK), ModeLayer.look(color))
        assertNull(ModeLayer.heldBy(color, R.string.themed_icons))
        assertEquals(R.string.mode_held_by_eink, ModeLayer.heldBy(color, R.string.disable_animations))
    }

    @Test
    fun `Show color lets Calm mode's grey through`() {
        val color = mine.copy(modeEink = true, more = MorePrefs(modeEinkColor = true))
        val calm = color.copy(modeCalm = true, modeCalmGrey = true)
        assertEquals(WindowLook(WHITE, WindowFilter.GREY, BLACK), ModeLayer.look(calm))
    }

    @Test
    fun `Allow animations gives back the user's own motion, and nothing else`() {
        val moving = mine.copy(modeEink = true, more = MorePrefs(modeEinkAnimations = true))
        val still = ModeLayer.applied(mine.copy(modeEink = true))
        val expected = still.copy(
            disableAnimations = false,
            scrollEffect = ScrollEffect.CUBE,
            drawerPageEffect = ScrollEffect.CUBE,
            pageIndicatorAutoHide = true,
            wallpaperScroll = true,
            wallpaperScrollMode = WallpaperScrollMode.ON.name,
            wallpaperZoom = true,
            more = moving.more
        )
        assertEquals(expected, ModeLayer.applied(moving))
        assertEquals(WindowLook(WHITE, WindowFilter.INK, BLACK), ModeLayer.look(moving))
        assertNull(ModeLayer.heldBy(moving, R.string.disable_animations))
        assertEquals(R.string.mode_held_by_eink, ModeLayer.heldBy(moving, R.string.themed_icons))
        val off = ModeLayer.applied(moving.copy(disableAnimations = true))
        assertEquals(true, off.disableAnimations)
    }

    // An opaque bar is drawn black, so its icons go light.
    @Test
    fun `the clock and buttons over an opaque bar are light`() {
        val opaque = mine.copy(modeEink = true, transparentStatus = false, transparentNav = false)
        val held = ModeLayer.applied(opaque)
        assertEquals(StatusBarIcons.DARK, held.darkStatusIcons)
        assertEquals(NavBarButtons.DARK, held.navBarButtons)
    }

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLACK = 0xFF000000.toInt()
    }
}
