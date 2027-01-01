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

    internal var header: View? = null
    internal var foot: View? = null

    // The list's height to be, the header's and the foot's.
    internal var onSizes: (Int, Int, Int) -> Unit = { _, _, _ -> }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        header?.let { measureChildWithMargins(it, widthMeasureSpec, 0, heightMeasureSpec, 0) }
        foot?.let { measureChildWithMargins(it, widthMeasureSpec, 0, heightMeasureSpec, 0) }
        val room = MeasureSpec.getSize(heightMeasureSpec) - paddingTop - paddingBottom
        onSizes(room, header?.measuredHeight ?: 0, foot?.measuredHeight ?: 0)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}
