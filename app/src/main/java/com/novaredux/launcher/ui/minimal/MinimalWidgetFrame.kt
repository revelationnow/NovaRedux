package com.novaredux.launcher.ui.minimal

import android.annotation.SuppressLint
import android.content.Context
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import kotlin.math.abs

// Minimal mode's stack of widgets (#40). A touch and hold anywhere on it,
// even where the widget's own views take touches, opens its menu: the frame
// watches every touch on the way down and keeps the stream once the hold is
// long enough, so the widget sees a cancel, not a tap.
@SuppressLint("ViewConstructor")
class MinimalWidgetFrame(context: Context, private val onHold: (View) -> Unit) : FrameLayout(context) {

    private val timeout = ViewConfiguration.getLongPressTimeout().toLong()
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var held = false
    private val hold = Runnable {
        held = true
        letGo()
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        onHold(this)
    }

    // Read here rather than on intercept: a stack keeps its parents from
    // intercepting (WidgetStackView), so its swipes never got there.
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        watch(event)
        // Kept from the press on, whatever is under it, so its lift still
        // cancels the hold; past the hold the widget gets no more of it.
        if (!held) super.dispatchTouchEvent(event)
        return true
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(hold)
        super.onDetachedFromWindow()
    }

    // The widget's press ends without a tap.
    private fun letGo() {
        val now = SystemClock.uptimeMillis()
        val cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, downX, downY, 0)
        super.dispatchTouchEvent(cancel)
        cancel.recycle()
    }

    private fun watch(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                held = false
                downX = event.x
                downY = event.y
                removeCallbacks(hold)
                postDelayed(hold, timeout)
            }
            MotionEvent.ACTION_MOVE ->
                if (abs(event.x - downX) > slop || abs(event.y - downY) > slop) removeCallbacks(hold)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(hold)
        }
    }
}
