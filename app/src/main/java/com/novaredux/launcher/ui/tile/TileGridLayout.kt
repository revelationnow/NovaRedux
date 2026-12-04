package com.novaredux.launcher.ui.tile

import android.annotation.SuppressLint
import android.content.Context
import android.view.ViewGroup
import com.novaredux.launcher.modes.tile.TileGrid

// Start's grid (#41): its tiles laid on squares, four across, each at the
// place TileGrid packed it, the squares as wide as the width allows.
@SuppressLint("ViewConstructor")
class TileGridLayout(context: Context, private val gap: Int) : ViewGroup(context) {

    // Where a tile sits and how big it is, in squares.
    class Params(val place: TileGrid.Place, val size: TileGrid.Size) : LayoutParams(0, 0)

    private var square = 0

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val inner = width - paddingLeft - paddingRight
        square = ((inner - gap * (TileGrid.COLUMNS - 1)) / TileGrid.COLUMNS).coerceAtLeast(0)
        var rows = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            val params = child.layoutParams as Params
            rows = maxOf(rows, params.place.row + params.size.height)
            child.measure(exactly(span(params.size.width)), exactly(span(params.size.height)))
        }
        val height = paddingTop + paddingBottom + span(rows).coerceAtLeast(0)
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            val place = (child.layoutParams as Params).place
            val x = paddingLeft + place.column * (square + gap)
            val y = paddingTop + place.row * (square + gap)
            child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
        }
    }

    // A square's side, before measure: for sizing what goes in a tile.
    fun squareFor(width: Int): Int =
        ((width - paddingLeft - paddingRight - gap * (TileGrid.COLUMNS - 1)) / TileGrid.COLUMNS).coerceAtLeast(0)

    private fun span(squares: Int) = if (squares <= 0) 0 else squares * square + (squares - 1) * gap

    private fun exactly(size: Int) = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)

    override fun checkLayoutParams(params: ViewGroup.LayoutParams?) = params is Params

    override fun generateDefaultLayoutParams(): LayoutParams =
        Params(TileGrid.Place(0, 0), TileGrid.Size.MEDIUM)
}
