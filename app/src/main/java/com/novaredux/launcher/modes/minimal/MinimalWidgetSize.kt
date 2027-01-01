package com.novaredux.launcher.modes.minimal

// How tall Minimal mode's stack is while its height is automatic (#40), in
// dp. A widget's least height is the smallest it can be squeezed to, where
// many leave their title or a row out, so one that says how many rows of a
// home screen it is made for gets those, by Android's own sizes for a phone's
// cells (its app widget guide): 118n - 16 upright and 66n - 15 on its side.
object MinimalWidgetSize {

    fun auto(leastDp: Int, rows: Int, upright: Boolean, screenDp: Int): Int {
        val cells = when {
            rows <= 0 -> 0
            upright -> UPRIGHT_ROW * rows - UPRIGHT_GAP
            else -> SIDE_ROW * rows - SIDE_GAP
        }
        // The names keep most of the screen.
        val most = (screenDp * MOST_SHARE).toInt().coerceAtLeast(LEAST)
        return maxOf(leastDp, cells).coerceIn(LEAST, most)
    }

    private const val LEAST = 72
    private const val MOST_SHARE = 0.4f
    private const val UPRIGHT_ROW = 118
    private const val UPRIGHT_GAP = 16
    private const val SIDE_ROW = 66
    private const val SIDE_GAP = 15
}
