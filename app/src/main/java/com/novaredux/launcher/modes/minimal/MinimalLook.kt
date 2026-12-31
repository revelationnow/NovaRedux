package com.novaredux.launcher.modes.minimal

import com.novaredux.launcher.data.MorePrefs
import com.novaredux.launcher.data.SettingEnumSerializer
import kotlin.math.pow

// What Minimal mode's home has behind it (#40): the phone's wallpaper, or a
// colour, a gradient or a photo of its own, which leaves the wallpaper be.
@kotlinx.serialization.Serializable(with = MinimalBackground.Names::class)
enum class MinimalBackground {
    WALLPAPER,
    COLOR,
    GRADIENT,
    PHOTO;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<MinimalBackground>("MinimalBackground", entries, WALLPAPER)
}

// How its clock is drawn: thin, bold, the hours over the minutes, or small.
@kotlinx.serialization.Serializable(with = MinimalClockStyle.Names::class)
enum class MinimalClockStyle {
    LIGHT,
    BOLD,
    STACKED,
    SMALL;

    object Names : SettingEnumSerializer<MinimalClockStyle>("MinimalClockStyle", entries, LIGHT)
}

// Minimal mode's colours, worked out from its settings alone, so what is
// automatic can be tested: whether its background is light, and so whether
// what is drawn on it is dark or white.
object MinimalLook {

    // The background's own colours until some are picked.
    const val COLOR = 0xFF1B2027.toInt()
    const val COLOR_END = 0xFF3D4F66.toInt()

    // What is drawn on a light background, and on a dark one.
    const val DARK_TEXT = 0xFF1B1B1F.toInt()
    const val LIGHT_TEXT = 0xFFFFFFFF.toInt()

    // "#RRGGBB" or "#AARRGGBB", as the colour sheet writes them; the
    // fallback for anything else ("" is Default).
    fun parse(raw: String, fallback: Int): Int {
        val digits = raw.removePrefix("#")
        val value = digits.toLongOrNull(HEX) ?: return fallback
        return when (digits.length) {
            RGB_DIGITS -> value.toInt() or OPAQUE
            ARGB_DIGITS -> value.toInt()
            else -> fallback
        }
    }

    // Relative luminance, 0 (black) to 1 (white), as WCAG has it.
    fun luminance(color: Int): Double =
        RED * linear(color shr RED_SHIFT) + GREEN * linear(color shr GREEN_SHIFT) + BLUE * linear(color)

    fun isLight(luminance: Double): Boolean = luminance > LIGHT_FROM

    // Whether its own background is light; null when that is the
    // wallpaper's to say.
    fun ownLight(more: MorePrefs, background: MinimalBackground): Boolean? {
        val top = parse(more.modeMinimalColor, COLOR)
        return when (background) {
            MinimalBackground.WALLPAPER -> null
            MinimalBackground.COLOR -> isLight(luminance(top))
            MinimalBackground.GRADIENT ->
                isLight((luminance(top) + luminance(parse(more.modeMinimalColorEnd, COLOR_END))) / 2)
            MinimalBackground.PHOTO -> isLight(photoLuminance(more.modeMinimalPhoto) * (1 - dim(more)))
        }
    }

    // How much black goes over a wallpaper or a photo, 0 to 1.
    fun dim(more: MorePrefs): Double = more.modeMinimalDim / PERCENT

    // A photo as stored: when it came in, which names its file, and how
    // light it is on the whole, in thousandths ("1767160000000|412").
    fun photoStamp(at: Long, luminance: Double): String = "$at$MARK${(luminance * THOUSAND).toInt()}"

    fun photoFile(stamp: String): String = stamp.substringBefore(MARK)

    private fun photoLuminance(stamp: String): Double =
        (stamp.substringAfter(MARK, "").toIntOrNull() ?: 0) / THOUSAND

    private fun linear(channel: Int): Double {
        val part = (channel and CHANNEL) / CHANNEL.toDouble()
        return if (part <= KNEE) part / SLOPE else ((part + OFFSET) / (1 + OFFSET)).pow(GAMMA)
    }

    private const val HEX = 16
    private const val RGB_DIGITS = 6
    private const val ARGB_DIGITS = 8
    private const val OPAQUE = 0xFF000000.toInt()
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val CHANNEL = 0xFF
    private const val RED = 0.2126
    private const val GREEN = 0.7152
    private const val BLUE = 0.0722
    private const val KNEE = 0.03928
    private const val SLOPE = 12.92
    private const val OFFSET = 0.055
    private const val GAMMA = 2.4
    // Above the point where black and white read alike (0.18): white, with
    // its shadow, stays the choice over middling pictures.
    private const val LIGHT_FROM = 0.35
    private const val PERCENT = 100.0
    private const val THOUSAND = 1000.0
    private const val MARK = '|'
}
