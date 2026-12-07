package com.novaredux.launcher.data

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
    // Tile mode (#41): home as Windows Phone's Start; each tile in its app's
    // own colour instead of the accent; wide tiles showing their newest
    // notification; sizes other than medium (modes/tile/TileGrid).
    val modeTile: Boolean = false,
    val modeTileAppColors: Boolean = false,
    val modeTileLive: Boolean = false,
    val modeTileSizes: String = ""
)
