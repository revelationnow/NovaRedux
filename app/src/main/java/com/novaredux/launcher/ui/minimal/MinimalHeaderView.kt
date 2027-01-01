package com.novaredux.launcher.ui.minimal

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.StackView
import androidx.core.view.children
import androidx.core.view.isVisible
import kotlin.math.abs

// What lies over Minimal mode's list (#40): the clock and widgets at its
// top, and the All apps link at its foot. An
// upright drag that starts on them is the list's, which carries them off the
// top as it scrolls, unless the widget under the finger has more of its own
// to scroll that way. Taps, holds and the stack's sideways swipes stay here,
// and a press on no view of it goes through to the list.
class MinimalHeaderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    // The list they scroll with.
    internal var list: () -> View? = { null }

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val hold = ViewConfiguration.getLongPressTimeout()
    private var downX = 0f
    private var downY = 0f
    private var decided = false
    private var passedTo: View? = null
    private val place = IntArray(2)
    private val bounds = Rect()

    // Read ahead of the views, as the stack keeps its parents from
    // intercepting; in screen coordinates, as the drag moves this view.
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            downX = event.rawX
            downY = event.rawY
            decided = false
            passedTo = null
        } else if (!decided && event.actionMasked == MotionEvent.ACTION_MOVE) {
            decide(event)
        }
        val target = passedTo ?: return super.dispatchTouchEvent(event)
        pass(event, target)
        return true
    }

    // Once, as the finger leaves where it came down: past a hold the press is
    // the menu's.
    private fun decide(event: MotionEvent) {
        val dx = event.rawX - downX
        val dy = event.rawY - downY
        if (abs(dx) <= slop && abs(dy) <= slop) return
        decided = true
        val upright = abs(dy) > abs(dx) && event.eventTime - event.downTime < hold
        if (upright && !scrolls(this, if (dy < 0) 1 else -1)) list()?.let { handOver(event, it) }
    }

    // The views here let go, and the list takes the drag up from where it
    // began.
    private fun handOver(event: MotionEvent, target: View) {
        val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
        super.dispatchTouchEvent(cancel)
        cancel.recycle()
        target.getLocationOnScreen(place)
        val down = MotionEvent.obtain(
            event.downTime, event.downTime, MotionEvent.ACTION_DOWN, downX - place[0], downY - place[1], 0
        )
        target.dispatchTouchEvent(down)
        down.recycle()
        passedTo = target
    }

    private fun pass(event: MotionEvent, target: View) {
        target.getLocationOnScreen(place)
        val copy = MotionEvent.obtain(event)
        copy.offsetLocation(event.rawX - place[0] - event.x, event.rawY - place[1] - event.y)
        target.dispatchTouchEvent(copy)
        copy.recycle()
    }

    // Whether something under the press scrolls that way; a stack widget
    // flips through its cards either way.
    private fun scrolls(view: View, direction: Int): Boolean {
        val pressed = view.isVisible && view.getGlobalVisibleRect(bounds) &&
            bounds.contains(downX.toInt(), downY.toInt())
        return pressed && (
            view.canScrollVertically(direction) || view is StackView ||
                view is ViewGroup && view.children.any { scrolls(it, direction) }
            )
    }
}
