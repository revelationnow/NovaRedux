package com.novaredux.launcher.ui.minimal

import android.content.Context
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.novaredux.launcher.ui.dp
import kotlin.math.abs
import kotlin.math.roundToInt

// Carries the list to a letter's first app a little each frame, so a finger
// down the wave alphabet runs the names by rather than flicking between
// screens of them. Its rows are all one height, which is how it knows where
// it is without laying the list out again.
internal class LetterScroll(private val list: RecyclerView) {

    // Where a letter's first app lands: a little under the top, whatever
    // room the list leaves there for the clock and widgets, which it
    // scrolls away.
    private val lead = leadPx(list.context)
    private var target = NONE
    private var at = 0f
    private var to = 0f

    // Where to next, from wherever the list is now; no further than its end.
    fun aim(position: Int) {
        list.stopScroll()
        target = position
        val row = rowHeight()
        if (row == 0) return
        at = offset(row).toFloat()
        val length = list.paddingTop + (list.adapter?.itemCount ?: 0) * row + list.paddingBottom
        val end = (length - list.height).coerceAtLeast(0)
        to = (list.paddingTop + position * row - lead).coerceIn(0, end).toFloat()
    }

    // One frame of it; false once it is there.
    fun step(millis: Long, tau: Float): Boolean {
        if (target == NONE) return false
        val row = rowHeight()
        val next = WaveMath.ease(at, to, millis, tau)
        val by = next.roundToInt() - at.roundToInt()
        if (row == 0 || next == to || abs(by) > list.height) {
            // The last of it, or further than is worth laying out the rows
            // between: straight there.
            land(row, next)
        } else {
            list.scrollBy(0, by)
        }
        at = next
        if (next == to || row == 0) target = NONE
        return target != NONE
    }

    private fun land(row: Int, next: Float) {
        val manager = list.layoutManager as? LinearLayoutManager ?: return
        if (row == 0 || next == to) {
            manager.scrollToPositionWithOffset(target, lead - list.paddingTop)
        } else {
            val first = ((next.toInt() - list.paddingTop) / row).coerceAtLeast(0)
            manager.scrollToPositionWithOffset(first, first * row - next.toInt())
        }
    }

    private fun rowHeight(): Int = list.getChildAt(0)?.height ?: 0

    private fun offset(row: Int): Int {
        val first = list.getChildAt(0) ?: return 0
        return list.getChildAdapterPosition(first) * row - first.top + list.paddingTop
    }

    companion object {
        fun leadPx(context: Context): Int = context.dp(LEAD_DP)

        private const val LEAD_DP = 8
        private const val NONE = -1
    }
}
