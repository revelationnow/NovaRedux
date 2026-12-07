package com.novaredux.launcher.ui.minimal

import android.graphics.Paint
import android.widget.TextView

// The shadow under Minimal mode's names, clock, letters and search button
// while they are white over the wallpaper; none on a mode's plain screen.
internal object MinimalShadow {

    fun apply(view: TextView, on: Boolean) {
        if (on) view.setShadowLayer(RADIUS, 0f, DY, COLOR) else view.setShadowLayer(0f, 0f, 0f, 0)
    }

    fun apply(paint: Paint, on: Boolean) {
        if (on) paint.setShadowLayer(RADIUS, 0f, DY, COLOR) else paint.clearShadowLayer()
    }

    private const val RADIUS = 4f
    private const val DY = 1f
    private const val COLOR = 0x99000000.toInt()
}
