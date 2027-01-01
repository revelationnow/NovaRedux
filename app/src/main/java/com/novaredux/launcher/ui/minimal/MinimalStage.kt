package com.novaredux.launcher.ui.minimal

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout

// Minimal mode's home (#40): the list fills all of it, the header (the
// clock and the widgets) lies over its top and the All apps link over its
// foot, and it leaves room for both (MinimalLists). So their heights are
// worked out before its own, in the same pass: a widget added never shows
// over a name.
class MinimalStage @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    // Its own, and those of what lies over the list's top and foot.
    internal data class Sizes(val list: Int = 0, val header: Int = 0, val foot: Int = 0)

    internal var header: View? = null
    internal var foot: View? = null
    internal var onSizes: (Sizes) -> Unit = {}

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val parts = listOf(header, foot).map {
            it?.let { part -> measureChildWithMargins(part, widthMeasureSpec, 0, heightMeasureSpec, 0) }
            it?.measuredHeight ?: 0
        }
        val room = MeasureSpec.getSize(heightMeasureSpec) - paddingTop - paddingBottom
        onSizes(Sizes(room, parts[0], parts[1]))
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}
