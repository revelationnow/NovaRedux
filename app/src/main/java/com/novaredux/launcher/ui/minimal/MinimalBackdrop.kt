package com.novaredux.launcher.ui.minimal

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.graphics.drawable.toDrawable
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.MorePrefs
import com.novaredux.launcher.modes.ModeLayer
import com.novaredux.launcher.modes.minimal.MinimalBackground
import com.novaredux.launcher.modes.minimal.MinimalLook
import kotlin.math.max

// What is behind Minimal mode's home (#40): its view's own background, over
// the wallpaper, so the window itself stays as it is (ModeWindows). Nothing
// while another mode's plain screen shows.
internal class MinimalBackdrop(private val view: View) {

    private data class Shown(
        val background: MinimalBackground,
        val color: String,
        val end: String,
        val photo: String,
        val dim: Int
    )

    private var shown: Shown? = null

    fun show(prefs: LauncherPrefs) {
        val more = prefs.more
        val plain = ModeLayer.look(prefs)?.onHome != null
        val next = if (plain) {
            Shown(MinimalBackground.WALLPAPER, "", "", "", 0)
        } else {
            Shown(
                MinimalSkin.background(view.context, more), more.modeMinimalColor, more.modeMinimalColorEnd,
                more.modeMinimalPhoto, more.modeMinimalDim
            )
        }
        if (next == shown) return
        shown = next
        val shade = if (plain) Color.TRANSPARENT else shade(more)
        when (next.background) {
            MinimalBackground.WALLPAPER -> view.background = shade.toDrawable()
            MinimalBackground.COLOR ->
                view.background = MinimalLook.parse(more.modeMinimalColor, MinimalLook.COLOR).toDrawable()
            MinimalBackground.GRADIENT -> view.background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    MinimalLook.parse(more.modeMinimalColor, MinimalLook.COLOR),
                    MinimalLook.parse(more.modeMinimalColorEnd, MinimalLook.COLOR_END)
                )
            )
            MinimalBackground.PHOTO -> MinimalPhoto.load(view.context, next.photo) { photo ->
                // Unless something else was picked while it was read.
                if (shown == next) view.background = PhotoDrawable(photo, shade)
            }
        }
    }

    // The dimming, as black over the picture.
    private fun shade(more: MorePrefs): Int = Color.argb((MinimalLook.dim(more) * OPAQUE).toInt(), 0, 0, 0)

    private companion object {
        const val OPAQUE = 255
    }
}

// A photo filling its bounds, cropped evenly either side, under its shade.
private class PhotoDrawable(private val photo: Bitmap, private val shade: Int) : Drawable() {

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fit = Matrix()

    override fun onBoundsChange(bounds: Rect) {
        val scale = max(bounds.width() / photo.width.toFloat(), bounds.height() / photo.height.toFloat())
        fit.setScale(scale, scale)
        fit.postTranslate(
            bounds.left + (bounds.width() - photo.width * scale) / 2,
            bounds.top + (bounds.height() - photo.height * scale) / 2
        )
    }

    override fun draw(canvas: Canvas) {
        canvas.drawBitmap(photo, fit, paint)
        canvas.drawColor(shade)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
