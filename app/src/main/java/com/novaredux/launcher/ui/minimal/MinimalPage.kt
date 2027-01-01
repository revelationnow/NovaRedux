package com.novaredux.launcher.ui.minimal

import android.view.View.MeasureSpec
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.novaredux.launcher.R

// What Minimal mode's one list holds (#40), top to bottom: the favorites and
// the recent apps, which fill a screen at least with the clear space after
// them, then every app A-Z. Knows where each row is, and how far down the
// list has gone.
internal class MinimalPage(
    private val list: RecyclerView,
    val favorites: MinimalAppsAdapter,
    val recents: MinimalAppsAdapter,
    val apps: MinimalAppsAdapter
) {

    val recentTitle = MinimalHeaderAdapter(R.string.search_apps_recent)
    private val end = MinimalEndAdapter()
    private val manager = LinearLayoutManager(list.context)
    private var style: MinimalAppsAdapter.Style? = null
    private var nameHeight = 0
    private var titleHeight = 0

    var rows = MinimalRows(emptyList(), 0)
        private set

    // Whether there is anything ahead of every app.
    var hasFirst = false

    // The clear space's row, which the All apps link lies on.
    val endRow: Int get() = rows.apps - 1

    // How far the list has scrolled from its top; null when it can't tell.
    val offset: Int?
        get() {
            val first = list.layoutManager?.getChildAt(0)
            val row = first?.let(list::getChildAdapterPosition) ?: RecyclerView.NO_POSITION
            return if (first == null || row < 0) null else rows.start(row) - first.top + list.paddingTop
        }

    init {
        list.layoutManager = manager
        list.adapter = ConcatAdapter(favorites, recentTitle, recents, end, apps)
    }

    fun style(style: MinimalAppsAdapter.Style) {
        if (style == this.style) return
        this.style = style
        favorites.style(style)
        recents.style(style)
        recentTitle.style(style)
        apps.style(style)
        nameHeight = 0
        titleHeight = 0
    }

    // Takes up what the adapters hold now: `room` is the list's height, less
    // the header over it, and `link` the All apps link's.
    fun refresh(room: Int, link: Int) {
        if (nameHeight == 0) nameHeight = heightOf(apps)
        if (titleHeight == 0) titleHeight = heightOf(recentTitle)
        val first = listOf(
            MinimalRows.Run(favorites.itemCount, nameHeight),
            MinimalRows.Run(recentTitle.itemCount, titleHeight),
            MinimalRows.Run(recents.itemCount, nameHeight)
        )
        end.height = if (hasFirst) (room - first.sumOf { it.count * it.height }).coerceAtLeast(link) else 0
        val runs = first + MinimalRows.Run(end.itemCount, end.height) + MinimalRows.Run(apps.itemCount, nameHeight)
        rows = MinimalRows(runs, runs.dropLast(1).sumOf { it.count })
    }

    // Straight to `to` px down the list.
    fun jump(to: Int) {
        val y = to - list.paddingTop
        val row = rows.at(y)
        // Its place is told from the end of the list's own top padding.
        manager.scrollToPositionWithOffset(row, rows.start(row) - y - list.paddingTop)
    }

    // The same, unless it is there.
    fun hold(at: Int) {
        if (offset != at) jump(at)
    }

    // A row's height, from one made for it.
    private fun <H : RecyclerView.ViewHolder> heightOf(adapter: RecyclerView.Adapter<H>): Int {
        if (adapter.itemCount == 0) return 0
        val holder = adapter.createViewHolder(list, adapter.getItemViewType(0))
        adapter.bindViewHolder(holder, 0)
        val width = MeasureSpec.makeMeasureSpec(list.resources.displayMetrics.widthPixels, MeasureSpec.EXACTLY)
        holder.itemView.measure(width, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        return holder.itemView.measuredHeight
    }
}
