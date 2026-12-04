package com.novaredux.launcher.modes.elderly

import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.modes.Hold
import com.novaredux.launcher.modes.Mode
import com.novaredux.launcher.modes.WindowLook
import com.novaredux.launcher.ui.LabelConfig
import com.novaredux.launcher.ui.LabelOverride
import com.novaredux.launcher.ui.NavBarButtons
import com.novaredux.launcher.ui.StatusBarIcons
import com.novaredux.launcher.ui.theme.ThemeMode

// Elderly mode (#38): NovaRedux easier to see and to use. Icons a third
// bigger everywhere, labels at their largest and allowed two lines, the
// biggest badges, page dots that stay, a drawer four across; a plain screen
// with black labels on white (or the reverse) for contrast, unless the
// wallpaper is kept, when labels get shadows; and the home screen locked
// against moves by accident, unless that option is off. The home grid stays
// as it is, so nothing on the home screen moves or goes missing.
object ElderlyMode : Mode {

    override fun on(prefs: LauncherPrefs): Boolean = prefs.more.modeElderly

    override val reason: Int = R.string.mode_held_by_elderly

    override val holds: List<Hold> = listOf(
        Hold(R.string.icon_size) { it.copy(iconScale = bigger(it.iconScale)) },
        Hold(R.string.dock_icon_scale) { it.copy(dockIconScale = bigger(it.dockIconScale)) },
        Hold(R.string.drawer_icon_scale) { it.copy(drawerIconScale = bigger(it.drawerIconScale)) },
        Hold(R.string.folder_icon_scale) { it.copy(folderIconScale = bigger(it.folderIconScale)) },
        // The largest size everywhere, the dock's, drawer's and folders' own
        // sizes set aside, and two lines where a name needs them.
        Hold(R.string.label_size, R.string.label_single_line, R.string.label_shadow) {
            val shadow = it.more.modeElderlyWallpaper
            it.copy(
                labelSize = LABEL_SIZE,
                labelSingleLine = false,
                labelShadow = shadow,
                labelConfig = plainLabels(it.labelConfig, shadow)
            )
        },
        Hold(R.string.dock_labels) { it.copy(dockLabels = true) },
        Hold(R.string.drawer_labels) { it.copy(drawerLabels = true) },
        Hold(R.string.folder_labels) { it.copy(folderLabels = true) },
        Hold(R.string.badge_size) { it.copy(badgeScale = BADGE_SCALE) },
        Hold(R.string.badge_outline) { it.copy(badgeOutline = true) },
        Hold(R.string.page_indicator_auto_hide) { it.copy(pageIndicatorAutoHide = false) },
        Hold(R.string.drawer_grid) {
            val columns = it.drawerColumns.takeIf { columns -> columns in 1..DRAWER_COLUMNS } ?: DRAWER_COLUMNS
            it.copy(drawerColumns = columns)
        },
        Hold(R.string.drawer_bg_opacity) { it.copy(drawerBgOpacity = 1f) },
        Hold(R.string.desktop_locked, applies = { it.more.modeElderlyLock }) { it.copy(desktopLocked = true) },
        // The plain screen's colours: the theme to match, labels and dots in
        // the look's colour, and the bars' icons dark over white.
        Hold(R.string.theme_mode, applies = ::plain) {
            it.copy(themeMode = if (it.more.modeElderlyDark) ThemeMode.DARK else ThemeMode.LIGHT)
        },
        Hold(R.string.label_color, applies = ::plain) { it.copy(labelColor = "") },
        Hold(R.string.page_indicator_color, applies = ::plain) { it.copy(pageIndicatorColor = "") },
        Hold(R.string.status_bar_icons, applies = ::plain) {
            it.copy(darkStatusIcons = if (it.transparentStatus) StatusBarIcons.AUTO else StatusBarIcons.DARK)
        },
        Hold(R.string.nav_bar_buttons, applies = ::plain) {
            it.copy(navBarButtons = if (it.transparentNav) NavBarButtons.AUTO else NavBarButtons.DARK)
        }
    )

    override fun look(prefs: LauncherPrefs): WindowLook? {
        if (!plain(prefs)) return null
        val dark = prefs.more.modeElderlyDark
        return WindowLook(background = if (dark) BLACK else WHITE, onHome = if (dark) WHITE else BLACK)
    }

    private fun plain(prefs: LauncherPrefs): Boolean = !prefs.more.modeElderlyWallpaper

    // A third bigger, and at least that, within the icon size's range.
    fun bigger(scale: Float): Float = (scale * ICONS).coerceIn(ICONS, ICONS_MAX)

    // The dock's, drawer's and folders' own sizes, single lines and shadows
    // set aside: shadows everywhere over the wallpaper, none on the plain
    // screen. Parsed here (LabelConfig.parse) as this runs off the main thread.
    private fun plainLabels(raw: String, shadow: Boolean): String {
        val config = LabelConfig.parse(raw)
        fun LabelOverride.plain() = copy(size = null, singleLine = null, shadow = null)
        return config.copy(dock = config.dock.plain(), drawer = config.drawer.plain(), folder = config.folder.plain())
            .encode()
    }

    const val ICONS = 1.3f
    private const val ICONS_MAX = 2f
    const val LABEL_SIZE = 18
    private const val BADGE_SCALE = 1.6f
    const val DRAWER_COLUMNS = 4
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val BLACK = 0xFF000000.toInt()
}
