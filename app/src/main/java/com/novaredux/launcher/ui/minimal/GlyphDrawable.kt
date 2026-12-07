package com.novaredux.launcher.ui.minimal

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import androidx.core.graphics.PathParser

// A one-colour icon drawn from its path data (a vector icon's, shared as a
// string), so it can carry Minimal mode's shadow over the wallpaper, which a
// VectorDrawable can't. `viewport` is the path's square; `size` the icon's.
internal class GlyphDrawable(pathData: String, private val viewport: Float, private val size: Int) : Drawable() {

    private val glyph: Path = PathParser.createPathFromPathData(pathData)
    private val drawn = Path()
    private val fit = Matrix()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun style(color: Int, shadow: Boolean) {
        paint.color = color
        MinimalShadow.apply(paint, shadow)
        invalidateSelf()
    }

    override fun onBoundsChange(bounds: Rect) {
        fit.setRectToRect(RectF(0f, 0f, viewport, viewport), RectF(bounds), Matrix.ScaleToFit.CENTER)
        glyph.transform(fit, drawn)
    }

    override fun draw(canvas: Canvas) {
        canvas.drawPath(drawn, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun getIntrinsicWidth(): Int = size

    override fun getIntrinsicHeight(): Int = size
}
