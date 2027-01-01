package com.novaredux.launcher.ui.minimal

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout

// Minimal mode's home (#40): the lists fill all of it, and the header (the
// clock and the widgets) lies over their top, which they leave clear for it
// and scroll it away with (MinimalLists). So its height is worked out before
// theirs, in the same pass: a widget added never shows over a name.
class MinimalStage @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    internal var header: View? = null
    internal var onHeaderHeight: (Int) -> Unit = {}

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        header?.let {
            measureChildWithMargins(it, widthMeasureSpec, 0, heightMeasureSpec, 0)
            onHeaderHeight(it.measuredHeight)
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}
