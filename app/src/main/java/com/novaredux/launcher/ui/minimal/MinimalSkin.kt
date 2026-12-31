package com.novaredux.launcher.ui.minimal

import android.app.WallpaperManager
import android.content.Context
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.MorePrefs
import com.novaredux.launcher.modes.ModeLayer
import com.novaredux.launcher.modes.minimal.MinimalBackground
import com.novaredux.launcher.modes.minimal.MinimalLook
import com.novaredux.launcher.modes.minimal.MinimalMode
import com.novaredux.launcher.modes.tile.TileMode
import com.novaredux.launcher.ui.WallpaperStatusIcons
import com.novaredux.launcher.ui.theme.PaletteFactory
import com.novaredux.launcher.ui.theme.PaletteRole
import com.novaredux.launcher.ui.theme.TonalPalette

// The colours Minimal mode's home is drawn in (#40): each part's own where
// one is picked, else dark or white by what is behind it, or the wallpaper's
// colours. Another mode's plain screen (Easy mode's, E-ink mode's) comes
// first, with its one colour for all of it.
class MinimalSkin private constructor(val names: Int, val clock: Int, val letters: Int, private val shadows: Boolean) {

    // Light text over a picture gets a shadow; dark text would only blur.
    fun shadowOn(color: Int): Boolean = shadows && MinimalLook.isLight(MinimalLook.luminance(color))

    companion object {
        // Asked of the system once per wallpaper, not on every change of
        // state (forgetWallpaper).
        private var wallpaperLight: Boolean? = null
        private var palette: TonalPalette? = null

        fun forgetWallpaper() {
            wallpaperLight = null
            palette = null
        }

        fun of(context: Context, prefs: LauncherPrefs): MinimalSkin {
            ModeLayer.look(prefs)?.onHome?.let { return MinimalSkin(it, it, it, shadows = false) }
            val more = prefs.more
            val light = isLight(context, more)
            val tones = if (more.modeMinimalTint) palette(context) else null
            val plain = if (light) MinimalLook.DARK_TEXT else MinimalLook.LIGHT_TEXT
            val auto = tones?.tone(PaletteRole.PRIMARY, if (light) TEXT_ON_LIGHT else TEXT_ON_DARK) ?: plain
            val names = MinimalLook.parse(more.modeMinimalNameColor, auto)
            // The clock and the letters go with the names until they have
            // colours of their own.
            val accent = tones?.tone(PaletteRole.PRIMARY, if (light) ACCENT_ON_LIGHT else ACCENT_ON_DARK) ?: names
            return MinimalSkin(
                names,
                MinimalLook.parse(more.modeMinimalClockColor, accent),
                MinimalLook.parse(more.modeMinimalLetterColor, accent),
                shadows = background(context, more) in PICTURES
            )
        }

        // The background in force: a photo that isn't on this phone (a
        // backup from another) leaves the wallpaper.
        fun background(context: Context, more: MorePrefs): MinimalBackground =
            if (more.modeMinimalBackground == MinimalBackground.PHOTO &&
                !MinimalPhoto.exists(context, more.modeMinimalPhoto)
            ) {
                MinimalBackground.WALLPAPER
            } else {
                more.modeMinimalBackground
            }

        // Whether the status bar over it wants dark icons; null while its
        // home isn't up on a background of its own.
        fun darkIcons(context: Context, prefs: LauncherPrefs): Boolean? {
            val shows = MinimalMode.on(prefs) && !TileMode.on(prefs) && ModeLayer.look(prefs)?.onHome == null
            return if (shows) MinimalLook.ownLight(prefs.more, background(context, prefs.more)) else null
        }

        private fun isLight(context: Context, more: MorePrefs): Boolean =
            MinimalLook.ownLight(more, background(context, more))
                // A light wallpaper dimmed by much is no longer light.
                ?: (MinimalLook.dim(more) < DIMMED && wallpaperLight(context))

        private fun wallpaperLight(context: Context): Boolean =
            wallpaperLight ?: (WallpaperStatusIcons.darkIcons(context) == true).also { wallpaperLight = it }

        // The wallpaper's colours, worked into tones as the palettes'
        // are; none from a wallpaper that gives none.
        private fun palette(context: Context): TonalPalette? = palette ?: runCatching {
            WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull()?.let {
            PaletteFactory.fromSeed(it.primaryColor.toArgb())
        }.also { palette = it }

        private val PICTURES = setOf(MinimalBackground.WALLPAPER, MinimalBackground.PHOTO)
        private const val DIMMED = 0.3
        private const val TEXT_ON_LIGHT = 20
        private const val TEXT_ON_DARK = 95
        private const val ACCENT_ON_LIGHT = 40
        private const val ACCENT_ON_DARK = 80
    }
}
