package com.novaredux.launcher.ui.minimal

import android.content.Context
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.novaredux.launcher.ui.dp
import kotlin.math.abs
import kotlin.math.roundToInt

// Carries the list to a letter's first app a little each frame, so a finger
// down the wave alphabet runs the names by rather than flicking between
// screens of them. `rows` tells it where each is without laying the list out
// again.
internal class LetterScroll(private val list: RecyclerView, private val rows: () -> MinimalRows) {

    // Where a letter's first app lands: a little under the top, whatever
    // room the list leaves there for the clock and widgets, which it
    // scrolls away.
    private val lead = leadPx(list.context)
    private var target = NONE
    private var at = 0f
    private var to = 0f

    // Where to next, from wherever the list is now; no further than its end.
    // `position` is among every app, which others can come before.
    fun aim(position: Int) {
        list.stopScroll()
        val rows = rows()
        target = rows.apps + position
        at = offset(rows).toFloat()
        val end = (list.paddingTop + rows.length + list.paddingBottom - list.height).coerceAtLeast(0)
        to = (list.paddingTop + rows.start(target) - lead).coerceIn(0, end).toFloat()
    }

    // One frame of it; false once it is there.
    fun step(millis: Long, tau: Float): Boolean {
        if (target == NONE) return false
        val next = WaveMath.ease(at, to, millis, tau)
        val by = next.roundToInt() - at.roundToInt()
        if (next == to || abs(by) > list.height) {
            // The last of it, or further than is worth laying out the rows
            // between: straight there.
            land(next)
        } else {
            list.scrollBy(0, by)
        }
        at = next
        if (next == to) target = NONE
        return target != NONE
    }

    private fun land(next: Float) {
        val manager = list.layoutManager as? LinearLayoutManager ?: return
        if (next == to) {
            manager.scrollToPositionWithOffset(target, lead - list.paddingTop)
        } else {
            val rows = rows()
            val first = rows.at(next.toInt() - list.paddingTop)
            manager.scrollToPositionWithOffset(first, rows.start(first) - next.toInt())
        }
    }

    private fun offset(rows: MinimalRows): Int {
        val first = list.layoutManager?.getChildAt(0) ?: return 0
        return rows.start(list.getChildAdapterPosition(first)) - first.top + list.paddingTop
    }

    companion object {
        fun leadPx(context: Context): Int = context.dp(LEAD_DP)

        private const val LEAD_DP = 8
        private const val NONE = -1
    }
}
