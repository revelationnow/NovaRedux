package com.novaredux.launcher.ui.minimal

import android.annotation.SuppressLint
import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import kotlin.math.abs

// A widget in Minimal mode's area (#40). A touch and hold anywhere on it,
// even where the widget's own views take touches, opens its menu: the frame
// watches every touch on the way down and takes the stream once the hold is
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
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        onHold(this)
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        watch(event)
        return held
    }

    // A press on none of the widget's views comes here: kept, so its lift
    // still cancels the hold.
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        watch(event)
        return true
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
