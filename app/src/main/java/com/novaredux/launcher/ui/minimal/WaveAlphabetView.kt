package com.novaredux.launcher.ui.minimal

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.novaredux.launcher.ui.FastScrollMath

// Minimal mode's letters (#40), after Niagara's wave alphabet: the list's
// letters down the right edge, small and faint. A finger on them swells the
// letters near it into a wave that bulges out over the list, largest under
// the finger, and the list jumps to that letter's first app, with a tick at
// each new letter; let go and the wave settles back. A touch that starts off
// the strip goes through to the list. TalkBack scrolls the list itself.
class WaveAlphabetView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    // The list's letters and where each starts (MinimalAppsAdapter).
    internal var sections: () -> List<FastScrollMath.Section> = { emptyList() }

    // A finger came down on the letters, before the list goes anywhere.
    internal var onTouched: () -> Unit = {}

    private var list: RecyclerView? = null
    private var letters: List<FastScrollMath.Section> = emptyList()
    private var centers = FloatArray(0)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.WHITE
    }
    private var color = Color.WHITE
    private var shadow = true
    private var fingerY = 0f
    private var current = -1

    // 0 at rest, 1 with a finger on the strip, eased between.
    private var wave = 0f
    private var settling: ValueAnimator? = null

    private val density = resources.displayMetrics.density
    private val band = BAND_DP * density
    private val reach = REACH_DP * density
    private val shift = SHIFT_DP * density
    private val maxPitch = MAX_PITCH_DP * density
    private val restSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, REST_SP, resources.displayMetrics)

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        MinimalShadow.apply(paint, true)
    }

    fun attach(list: RecyclerView) {
        this.list = list
    }

    // Takes the list's letters up again, once it has changed.
    fun refresh() {
        letters = sections()
        place()
        invalidate()
    }

    fun style(color: Int, shadow: Boolean) {
        if (color == this.color && shadow == this.shadow) return
        this.color = color
        this.shadow = shadow
        paint.color = color
        MinimalShadow.apply(paint, shadow)
        invalidate()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        place()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val rest = width - paddingRight - band / 2f
        for (i in letters.indices) {
            val swell = wave * WaveMath.swell(centers[i] - fingerY, reach)
            paint.textSize = restSize * (1f + swell * (MAX_SCALE - 1f))
            paint.alpha = (REST_ALPHA + (OPAQUE - REST_ALPHA) * swell).toInt()
            paint.typeface = if (i == current && wave > 0f) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            val baseline = centers[i] - (paint.ascent() + paint.descent()) / 2f
            canvas.drawText(letters[i].label, rest - swell * shift, baseline, paint)
        }
    }

    @Suppress("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (letters.isEmpty() || event.x < width - paddingRight - band) return false
                // Neither the home screen nor the list gets this drag.
                parent?.requestDisallowInterceptTouchEvent(true)
                onTouched()
                list?.stopScroll()
                current = -1
                follow(event.y)
                settle(1f)
            }
            MotionEvent.ACTION_MOVE -> follow(event.y)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> settle(0f)
        }
        return true
    }

    override fun onDetachedFromWindow() {
        settling?.cancel()
        super.onDetachedFromWindow()
    }

    private fun place() {
        centers = WaveMath.centers(letters.size, paddingTop.toFloat(), (height - paddingBottom).toFloat(), maxPitch)
    }

    // The finger's letter: a tick and the list at its first app, each time
    // it changes. Past either end the wave stays on the end letter.
    private fun follow(y: Float) {
        fingerY = if (centers.isEmpty()) y else y.coerceIn(centers.first(), centers.last())
        invalidate()
        val index = WaveMath.nearest(centers, fingerY)
        if (index < 0 || index == current) return
        current = index
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        (list?.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(letters[index].position, 0)
    }

    private fun settle(to: Float) {
        settling?.cancel()
        settling = ValueAnimator.ofFloat(wave, to).apply {
            duration = SETTLE_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                wave = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private companion object {
        // The strip's width at rest, where a touch starts the wave; how far
        // the wave reaches up and down from the finger, and how far out the
        // letter under it moves; the letters' most spacing.
        const val BAND_DP = 48f
        const val REACH_DP = 96f
        const val SHIFT_DP = 56f
        const val MAX_PITCH_DP = 28f
        const val REST_SP = 12f
        const val MAX_SCALE = 2.6f
        const val REST_ALPHA = 150
        const val OPAQUE = 255
        const val SETTLE_MS = 180L
    }
}
