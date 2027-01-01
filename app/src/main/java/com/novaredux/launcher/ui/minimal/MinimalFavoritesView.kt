package com.novaredux.launcher.ui.minimal

import android.content.Context
import android.util.AttributeSet
import androidx.recyclerview.widget.RecyclerView

// Minimal mode's favorites (#40): names fade out over the All apps link
// under them. Not at the top: that fade would sit at the padding left for
// the clock and widgets, across whichever name had scrolled up there.
class MinimalFavoritesView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : RecyclerView(context, attrs) {

    override fun getTopFadingEdgeStrength(): Float = 0f
}
