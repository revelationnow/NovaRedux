package com.novaredux.launcher.ui.minimal

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.core.graphics.withTranslation
import androidx.recyclerview.widget.RecyclerView
import com.novaredux.launcher.ui.dp

// Minimal mode's list (#40). While the All apps link lies over its foot, the
// names end above the link, fading out as they near it.
class MinimalListView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : RecyclerView(context, attrs) {

    private val fade = context.dp(FADE_DP)
    private val paint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
    private var covered = 0
    private var depth = 0

    // The link covers `foot` px, with `under` px of rows still to come up
    // past it: 0 once it goes up with them.
    internal fun cover(foot: Int, under: Int) {
        val deep = under.coerceIn(0, fade)
        if (foot == covered && deep == depth) return
        covered = foot
        if (deep != depth && deep > 0) {
            paint.shader = LinearGradient(0f, 0f, 0f, deep.toFloat(), CLEAR, SOLID, Shader.TileMode.CLAMP)
        }
        depth = deep
        invalidate()
    }

    override fun dispatchDraw(canvas: Canvas) {
        if (depth == 0) {
            super.dispatchDraw(canvas)
            return
        }
        val end = (height - covered).toFloat()
        val saved = canvas.saveLayer(0f, 0f, width.toFloat(), end, null)
        canvas.clipRect(0f, 0f, width.toFloat(), end)
        super.dispatchDraw(canvas)
        canvas.withTranslation(0f, end - depth) { drawRect(0f, 0f, width.toFloat(), depth.toFloat(), paint) }
        canvas.restoreToCount(saved)
    }

    // A press beside the link scrolls, and opens no name hidden there.
    override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
        val taken = super.onInterceptTouchEvent(e)
        val hidden = depth > 0 && e.actionMasked == MotionEvent.ACTION_DOWN && e.y >= height - covered
        return taken || hidden
    }

    private companion object {
        const val FADE_DP = 24
        const val CLEAR = 0x00000000
        const val SOLID = 0xFF000000.toInt()
    }
}
