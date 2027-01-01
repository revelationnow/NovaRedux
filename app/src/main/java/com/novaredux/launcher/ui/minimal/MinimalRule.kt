package com.novaredux.launcher.ui.minimal

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.View
import com.novaredux.launcher.ui.dp

// The short line over the titles of Minimal mode's recent apps and every app
// (#40), which sets each apart from the names before it: a title's
// background, drawn near its top where the names start.
internal class MinimalRule(context: Context) : Drawable() {

    private val start = context.dp(START_DP).toFloat()
    private val top = context.dp(TOP_DP).toFloat()
    private val long = context.dp(LONG_DP).toFloat()
    private val thick = context.dp(THICK_DP).toFloat()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun style(style: MinimalAppsAdapter.Style) {
        paint.color = style.textColor
        MinimalShadow.apply(paint, style.shadow)
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        val fromRight = layoutDirection == View.LAYOUT_DIRECTION_RTL
        val x = if (fromRight) bounds.right - start - long else bounds.left + start
        val y = bounds.top + top
        canvas.drawRoundRect(x, y, x + long, y + thick, thick / 2, thick / 2, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        // The names' (item_minimal_app), and so the titles'.
        const val START_DP = 24

        private const val TOP_DP = 10
        private const val LONG_DP = 40
        private const val THICK_DP = 2
    }
}
