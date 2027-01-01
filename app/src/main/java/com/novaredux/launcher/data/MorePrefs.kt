package com.novaredux.launcher.data

import com.novaredux.launcher.modes.minimal.MinimalBackground
import com.novaredux.launcher.modes.minimal.MinimalClockStyle
import com.novaredux.launcher.ui.LabelFont
import kotlinx.serialization.Serializable

// Settings past LauncherPrefs' limit (see its last field), read and written
// with it: each field is filled from the stored key named after it, as
// LauncherPrefs' own are (Pref, PrefStoreFormat).
@Serializable
data class MorePrefs(
    // Export PNG in a desktop item's long-press menu.
    val labsExportPng: Boolean = false,
    // Modes' Advanced switch for power users (#37): the modes may change
    // Android's own color correction, so the whole phone follows, once
    // WRITE_SECURE_SETTINGS has been granted over adb.
    val modeSystemColor: Boolean = false,
    // E-ink mode (#27) for color e-paper: NovaRedux in its own colors, and
    // the user's own animations, where the mode draws in grey and keeps still.
    val modeEinkColor: Boolean = false,
    val modeEinkAnimations: Boolean = false,
    // Easy mode (#38): bigger, clearer and steadier; white on black
    // instead of black on white; the wallpaper kept (labels shadowed)
    // instead of a plain screen; the home screen locked unless turned off.
    val modeEasy: Boolean = false,
    val modeEasyDark: Boolean = false,
    val modeEasyWallpaper: Boolean = false,
    val modeEasyLock: Boolean = true,
    // Color blind mode (#39) and its filter, as Android's color correction
    // numbers them: 12 red-green (deuteranomaly), 11 green-red
    // (protanomaly), 13 blue-yellow (tritanomaly).
    val modeColorBlind: Boolean = false,
    val modeColorBlindFilter: Int = 12,
    // Minimal mode (#40): home a list of every app A-Z, with their icons
    // unless turned off, under its clock, unless turned off, and its own
    // widgets (modes/minimal/MinimalWidgets, "id:provider" entries).
    val modeMinimal: Boolean = false,
    val modeMinimalIcons: Boolean = true,
    val modeMinimalClock: Boolean = true,
    val modeMinimalWidgets: String = "",
    // Their stack's height in dp, the least of them for the widgets' own.
    val modeMinimalWidgetHeight: Int = 60,
    // Its favorites, in order (modes/minimal/MinimalFavorites).
    val modeMinimalFavorites: String = "",
    // How many recent apps show under them; 0 for none.
    val modeMinimalRecents: Int = 0,
    // Its look (modes/minimal/MinimalLook): what is behind it, the colours
    // of its own background ("" the defaults), its photo's stamp and the
    // black over a picture in percent; the names', clock's and letters'
    // colours ("" automatic), or the wallpaper's; names in sp, icons in dp.
    val modeMinimalBackground: MinimalBackground = MinimalBackground.WALLPAPER,
    val modeMinimalColor: String = "",
    val modeMinimalColorEnd: String = "",
    val modeMinimalPhoto: String = "",
    val modeMinimalDim: Int = 0,
    val modeMinimalTint: Boolean = false,
    val modeMinimalNameColor: String = "",
    val modeMinimalClockColor: String = "",
    val modeMinimalLetterColor: String = "",
    val modeMinimalTextSize: Int = 22,
    val modeMinimalIconSize: Int = 32,
    val modeMinimalFont: LabelFont = LabelFont.DEFAULT,
    val modeMinimalClockStyle: MinimalClockStyle = MinimalClockStyle.LIGHT,
    // Tile mode (#41): home as Windows Phone's Start; each tile in its app's
    // own colour instead of the accent; wide tiles showing their newest
    // notification; sizes other than medium (modes/tile/TileGrid).
    val modeTile: Boolean = false,
    val modeTileAppColors: Boolean = false,
    val modeTileLive: Boolean = false,
    val modeTileSizes: String = ""
)
