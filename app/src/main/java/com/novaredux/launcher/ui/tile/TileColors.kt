package com.novaredux.launcher.ui.tile

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.Drawable
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get

// Tile mode's App colors (#41): a tile in its icon's own colour, the icon's
// opaque pixels averaged and darkened if need be so the white name reads.
// Kept per item until Start is made again.
class TileColors {

    private val known = mutableMapOf<String, Int>()

    fun of(key: String, icon: Drawable): Int = known.getOrPut(key) { average(icon) }

    private fun average(icon: Drawable): Int {
        val bitmap = createBitmap(SAMPLE, SAMPLE, Bitmap.Config.ARGB_8888)
        val bounds = icon.copyBounds()
        icon.setBounds(0, 0, SAMPLE, SAMPLE)
        bitmap.applyCanvas { icon.draw(this) }
        icon.bounds = bounds
        var red = 0L
        var green = 0L
        var blue = 0L
        var count = 0
        for (x in 0 until SAMPLE) for (y in 0 until SAMPLE) {
            val pixel = bitmap[x, y]
            if (Color.alpha(pixel) < OPAQUE) continue
            red += Color.red(pixel)
            green += Color.green(pixel)
            blue += Color.blue(pixel)
            count++
        }
        bitmap.recycle()
        if (count == 0) return Color.DKGRAY
        val hsv = FloatArray(HSV)
        Color.RGBToHSV((red / count).toInt(), (green / count).toInt(), (blue / count).toInt(), hsv)
        hsv[VALUE] = hsv[VALUE].coerceAtMost(MAX_VALUE)
        return Color.HSVToColor(hsv)
    }

    private companion object {
        const val SAMPLE = 16
        const val OPAQUE = 200
        const val MAX_VALUE = 0.7f
        const val HSV = 3
        const val VALUE = 2
    }
}
