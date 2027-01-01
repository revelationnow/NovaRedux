package com.novaredux.launcher.ui.minimal

import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView

// The clear space that ends what Minimal mode's home opens on (#40), and
// that the All apps link lies on: as tall as it takes for every app to start
// past the foot of the screen. Not there at a height of 0.
internal class MinimalEndAdapter : RecyclerView.Adapter<MinimalEndAdapter.Holder>() {

    var height = 0
        set(value) {
            if (value == field) return
            val before = field
            field = value
            when {
                before == 0 -> notifyItemInserted(0)
                value == 0 -> notifyItemRemoved(0)
                // With a payload, so the row is kept rather than swapped.
                else -> notifyItemChanged(0, HEIGHT)
            }
        }

    override fun getItemCount(): Int = if (height > 0) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val space = View(parent.context)
        space.layoutParams = RecyclerView.LayoutParams(MATCH_PARENT, height)
        space.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        return Holder(space)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.itemView.updateLayoutParams { height = this@MinimalEndAdapter.height }
    }

    class Holder(space: View) : RecyclerView.ViewHolder(space)

    private companion object {
        const val HEIGHT = "height"
    }
}
