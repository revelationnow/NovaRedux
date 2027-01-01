package com.novaredux.launcher.modes.eink

import com.novaredux.launcher.R
import com.novaredux.launcher.data.IconGlass
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.Hold
import com.novaredux.launcher.modes.Mode
import com.novaredux.launcher.modes.WindowFilter
import com.novaredux.launcher.modes.WindowLook
import com.novaredux.launcher.ui.DrawerStyle
import com.novaredux.launcher.ui.LabelConfig
import com.novaredux.launcher.ui.NavBarButtons
import com.novaredux.launcher.ui.ScrollEffect
import com.novaredux.launcher.ui.SearchBarConfig
import com.novaredux.launcher.ui.StatusBarIcons
import com.novaredux.launcher.ui.WallpaperScrollMode
import com.novaredux.launcher.ui.theme.ThemeMode

// E-ink mode (#27): NovaRedux the way e-paper draws well. Every frame of
// motion is a partial redraw that smears, blur and soft shadows dither into
// grey noise, and see-through surfaces show the mess behind them. So: no
// motion, nothing see-through, no shadows, one-colour icons, paper or ink,
// and a plain screen in place of the wallpaper. Color e-paper can have the
// colors back (Show color), and a quick panel the motion (Allow animations).
object EinkMode : Mode {

    override fun on(prefs: LauncherPrefs): Boolean = prefs.modeEink

    override val reason: Int = R.string.mode_held_by_eink

    override val holds: List<Hold> = listOf(
        Hold(R.string.disable_animations, applies = ::still) { it.copy(disableAnimations = true) },
        Hold(R.string.scroll_effect, applies = ::still) { it.copy(scrollEffect = ScrollEffect.NONE) },
        Hold(R.string.drawer_page_effect, applies = ::still) { it.copy(drawerPageEffect = ScrollEffect.NONE) },
        // Pages turn in one redraw where a scrolling list smears; Scrolling
        // drawer keeps the drawer's own style.
        Hold(R.string.drawer_style, applies = { !it.modeEinkScrollDrawer }) {
            it.copy(drawerStyle = DrawerStyle.PAGED_GRID)
        },
        Hold(R.string.page_indicator_auto_hide, applies = ::still) { it.copy(pageIndicatorAutoHide = false) },
        Hold(R.string.wallpaper_scroll, applies = ::still) {
            it.copy(wallpaperScroll = false, wallpaperScrollMode = WallpaperScrollMode.OFF.name)
        },
        Hold(R.string.wallpaper_zoom, applies = ::still) { it.copy(wallpaperZoom = false) },
        Hold(R.string.blur_wallpaper) { it.copy(blurWallpaper = false) },
        Hold(R.string.label_shadow) { it.copy(labelShadow = false, labelConfig = withoutShadows(it.labelConfig)) },
        Hold(R.string.icon_shadow) { it.copy(iconShadow = false) },
        Hold(R.string.folder_shadow) { it.copy(folderShadow = false) },
        Hold(R.string.show_scrims) { it.copy(showScrims = false) },
        Hold(R.string.drawer_bg_opacity) { it.copy(drawerBgOpacity = 1f) },
        Hold(R.string.dock_bg_opacity) { it.copy(dockBgOpacity = 1f) },
        Hold(R.string.icon_glass) { it.copy(iconGlass = IconGlass.OFF) },
        // The search bars, at home, in the drawer and in the search window:
        // outlined, with no shadow or glass (whose rows share the icons'
        // Glass title), so a bar reads on paper as a line, not a smudge.
        Hold(R.string.search_bar_shadow, R.string.search_bar_wireframe, R.string.drawer_bar_filled) {
            it.copy(searchBarConfig = outlinedBars(it.searchBarConfig))
        },
        Hold(R.string.themed_icons, applies = ::grey) { it.copy(themedIcons = true) },
        Hold(R.string.themed_icons_autogen, applies = ::grey) { it.copy(themedIconsAutogen = true) },
        Hold(R.string.theme_mode) { it.copy(themeMode = if (it.modeEinkDark) ThemeMode.DARK else ThemeMode.LIGHT) },
        // Labels and the page indicator in the mode's black or white (look),
        // and the clock and buttons to match: dark over paper, light over ink
        // or an opaque bar.
        Hold(R.string.label_color) { it.copy(labelColor = "") },
        Hold(R.string.page_indicator_color) { it.copy(pageIndicatorColor = "") },
        Hold(R.string.status_bar_icons) {
            it.copy(darkStatusIcons = if (it.transparentStatus) StatusBarIcons.AUTO else StatusBarIcons.DARK)
        },
        Hold(R.string.nav_bar_buttons) {
            it.copy(navBarButtons = if (it.transparentNav) NavBarButtons.AUTO else NavBarButtons.DARK)
        }
    )

    // Black on paper, or white on ink with White on black; Keep the
    // wallpaper keeps the colours and shows the wallpaper behind them. With
    // Show color there is no filter of the mode's own, so another mode's
    // (Calm mode's grey, Color blind mode's) still applies.
    override fun look(prefs: LauncherPrefs): WindowLook = WindowLook(
        background = when {
            prefs.modeEinkWallpaper -> null
            prefs.modeEinkDark -> INK
            else -> PAPER
        },
        filter = WindowFilter.INK.takeIf { grey(prefs) },
        onHome = if (prefs.modeEinkDark) PAPER else INK
    )

    private fun still(prefs: LauncherPrefs): Boolean = !prefs.more.modeEinkAnimations

    private fun grey(prefs: LauncherPrefs): Boolean = !prefs.more.modeEinkColor

    // Labels' own shadows, per surface, go too. LabelConfig.parse, as this
    // runs off the main thread, where decode keeps its last answer.
    private fun withoutShadows(raw: String): String {
        val config = LabelConfig.parse(raw)
        return config.copy(
            dock = config.dock.copy(shadow = null),
            drawer = config.drawer.copy(shadow = null),
            folder = config.folder.copy(shadow = null)
        ).encode()
    }

    private fun outlinedBars(raw: String): String {
        val bars = SearchBarConfig.decode(raw)
        val off = IconGlass.OFF.name
        return bars.copy(
            desktop = bars.desktop.copy(shadow = false, glass = off, wireframe = true),
            drawer = bars.drawer.copy(shadow = false, glass = off, filled = false),
            window = bars.window?.copy(shadow = false, glass = off, wireframe = true)
        ).encode()
    }

    private const val PAPER = 0xFFFFFFFF.toInt()
    private const val INK = 0xFF000000.toInt()
}
