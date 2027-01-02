package com.novaredux.launcher.ui.minimal

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.AnimationUtils
import androidx.core.view.ViewCompat
import com.novaredux.launcher.ui.FastScrollMath

// Minimal mode's letters (#40), after Niagara's wave alphabet: the list's
// letters down the right edge. A finger on them raises a wave out over the
// list, a fisheye with the letter under the finger largest and those near it
// spread apart to make room; it stays clear of the finger, moving out with it.
// The list runs to that letter's first app, with a tick at each new letter;
// let go and the wave settles back. Everything that moves eases there frame
// by frame, so nothing jumps between letters. A touch that starts off the
// strip goes through to the list. TalkBack scrolls the list itself.
//
// They start under the widgets at the top (startAt) and take more of the
// edge as the list scrolls those away.
class WaveAlphabetView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    // The list's letters and where each starts (MinimalAppsAdapter).
    internal var sections: () -> List<FastScrollMath.Section> = { emptyList() }

    // A finger came down on the letters, before the list goes anywhere.
    internal var onTouched: () -> Unit = {}

    // The letter under the finger, each time it changes; null once let go.
    internal var onLetter: (String?) -> Unit = {}

    // Off, with animations: the wave and the list are at once where they go.
    internal var animated = true

    // How far down the edge the letters' room starts, which MinimalLists
    // keeps under the widgets as they scroll away. Not while a finger is on
    // the letters, which would slide out from under it as the list runs to a
    // letter: they ease there once it lets go.
    var startAt = 0
        set(value) {
            if (field == value) return
            field = value
            if (waveTo == 0f && !moving) {
                top = value.toFloat()
                place()
                invalidate()
            } else {
                move()
            }
        }
    private var top = 0f

    // What runs the list to a letter.
    internal var scroll: LetterScroll? = null
    private var letters: List<FastScrollMath.Section> = emptyList()
    private var centers = FloatArray(0)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.LINEAR_TEXT_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.WHITE
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private var color = Color.WHITE
    private var shadow = true
    private var current = -1

    // Where the wave is and where it is going: how far up it is (0 at rest),
    // the height of its middle, and how far out from the edge that comes.
    private var wave = 0f
    private var waveTo = 0f
    private var middle = 0f
    private var middleTo = 0f
    private var out = 0f
    private var outTo = 0f
    private var moving = false
    private var lastFrame = 0L
    private val frame = Runnable(::step)

    private val density = resources.displayMetrics.density
    private val band = BAND_DP * density
    private val reach = REACH_DP * density
    private val restSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, REST_SP, resources.displayMetrics)

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        MinimalShadow.apply(paint, true)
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
            val away = centers[i] - middle
            val swell = wave * WaveMath.swell(away, reach)
            paint.textSize = restSize * (1f + swell * (MAX_SCALE - 1f))
            paint.alpha = (REST_ALPHA + (OPAQUE - REST_ALPHA) * swell).toInt()
            val center = centers[i] + wave * WaveMath.spread(away, reach)
            val baseline = center - (paint.ascent() + paint.descent()) / 2f
            canvas.drawText(letters[i].label, rest - swell * out, baseline, paint)
        }
    }

    @Suppress("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val onStrip = event.x >= width - paddingRight - band && event.y >= top
                if (letters.isEmpty() || !onStrip) return false
                // Neither the home screen nor the list gets this drag.
                parent?.requestDisallowInterceptTouchEvent(true)
                onTouched()
                current = -1
                waveTo = 1f
                follow(event)
                // It rises where the finger is, unless one is still settling.
                if (wave == 0f) {
                    middle = middleTo
                    out = outTo
                }
            }
            MotionEvent.ACTION_MOVE -> follow(event)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                waveTo = 0f
                onLetter(null)
                move()
            }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(frame)
        moving = false
        super.onDetachedFromWindow()
    }

    private fun place() {
        val bottom = (height - paddingBottom).toFloat()
        val first = (paddingTop + top).coerceAtMost(bottom)
        centers = WaveMath.centers(letters.size, first, bottom, MAX_PITCH_DP * density)
        // A finger wandering sideways on the letters isn't Back.
        val strip = Rect((width - paddingRight - band).toInt(), first.toInt(), width, bottom.toInt())
        ViewCompat.setSystemGestureExclusionRects(this, if (letters.isEmpty()) emptyList() else listOf(strip))
    }

    // The finger's letter: a tick and the list on its way to its first app,
    // each time it changes. Past either end the wave stays on the end letter.
    private fun follow(event: MotionEvent) {
        if (centers.isEmpty()) return
        middleTo = event.y.coerceIn(centers.first(), centers.last())
        val rest = width - paddingRight - band / 2f
        outTo = (rest - event.x + CLEAR_DP * density).coerceIn(OUT_DP * density, rest - band / 2f)
        val index = WaveMath.nearest(centers, middleTo)
        if (index != current) {
            current = index
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onLetter(letters[index].label)
            scroll?.aim(letters[index].position)
        }
        move()
    }

    private fun move() {
        if (moving) return
        moving = true
        lastFrame = AnimationUtils.currentAnimationTimeMillis()
        postOnAnimation(frame)
    }

    // One frame: everything a part of the way left to go, until it is there.
    private fun step() {
        val now = AnimationUtils.currentAnimationTimeMillis()
        val millis = (now - lastFrame).coerceIn(1L, LONGEST_FRAME_MS)
        lastFrame = now
        wave = WaveMath.ease(wave, waveTo, millis, if (animated) RISE_MS else 0f)
        middle = WaveMath.ease(middle, middleTo, millis, if (animated) FOLLOW_MS else 0f)
        out = WaveMath.ease(out, outTo, millis, if (animated) FOLLOW_MS else 0f)
        val scrolling = scroll?.step(millis, if (animated) LIST_MS else 0f) == true
        // Let go: the letters take the room the list has left them by now.
        if (waveTo == 0f && top != startAt.toFloat()) {
            top = WaveMath.ease(top, startAt.toFloat(), millis, if (animated) RISE_MS else 0f)
            place()
        }
        invalidate()
        val waving = wave != waveTo || middle != middleTo || out != outTo
        val settling = waveTo == 0f && top != startAt.toFloat()
        moving = scrolling || waving || settling
        if (moving) postOnAnimation(frame)
    }

    private companion object {
        // The strip's width at rest, where a touch starts the wave; how far
        // the wave reaches up and down from the finger; how far out its
        // middle comes, at the least, and past the finger; the letters' most
        // spacing.
        const val BAND_DP = 48f
        const val REACH_DP = 130f
        const val OUT_DP = 76f
        const val CLEAR_DP = 64f
        const val MAX_PITCH_DP = 28f
        const val REST_SP = 13f
        const val MAX_SCALE = 2.6f
        const val REST_ALPHA = 190
        const val OPAQUE = 255

        // How quickly each eases to where it is going (WaveMath.ease): the
        // wave stays close under the finger, the list runs a little behind.
        const val RISE_MS = 55f
        const val FOLLOW_MS = 22f
        const val LIST_MS = 60f
        const val LONGEST_FRAME_MS = 48L
    }
}
