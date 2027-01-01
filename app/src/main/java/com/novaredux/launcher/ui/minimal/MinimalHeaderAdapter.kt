package com.novaredux.launcher.ui.minimal

import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.novaredux.launcher.ui.dp

// A small title between two runs of Minimal mode's names (#40): "Recent",
// over the recent apps. There only while `shown`, and under a short line
// while `ruled`.
internal class MinimalHeaderAdapter(@StringRes private val title: Int) :
    RecyclerView.Adapter<MinimalHeaderAdapter.Holder>() {

    private var style = MinimalAppsAdapter.Style()

    var shown = false
        set(value) {
            if (value == field) return
            field = value
            if (value) notifyItemInserted(0) else notifyItemRemoved(0)
        }

    // Whether there are names over it to set it apart from.
    var ruled = false
        set(value) {
            if (value == field) return
            field = value
            if (shown) notifyItemChanged(0)
        }

    fun style(style: MinimalAppsAdapter.Style) {
        if (style == this.style) return
        this.style = style
        if (shown) notifyItemChanged(0)
    }

    override fun getItemCount(): Int = if (shown) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = TextView(parent.context).apply {
            layoutParams = RecyclerView.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
            gravity = Gravity.BOTTOM or Gravity.START
            minHeight = context.dp(HEIGHT_DP)
            // Lined up with the names' rows (item_minimal_app).
            setPaddingRelative(context.dp(START_DP), 0, context.dp(START_DP), context.dp(BOTTOM_DP))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SP)
            alpha = FAINT
        }
        ViewCompat.setAccessibilityHeading(view, true)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.text.setText(title)
        holder.text.setTextColor(style.textColor)
        holder.text.typeface = style.font
        MinimalShadow.apply(holder.text, style.shadow)
        holder.text.background = if (ruled) MinimalRule(holder.text.context).apply { style(style) } else null
    }

    class Holder(val text: TextView) : RecyclerView.ViewHolder(text)

    private companion object {
        const val HEIGHT_DP = 52
        const val START_DP = MinimalRule.START_DP
        const val BOTTOM_DP = 6
        const val TEXT_SP = 14f
        const val FAINT = 0.75f
    }
}
