package com.novaredux.launcher.ui.minimal

import android.animation.ValueAnimator
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.animation.DecelerateInterpolator
import androidx.core.animation.doOnEnd
import androidx.core.view.isEmpty
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.novaredux.launcher.databinding.ActivityLauncherBinding
import kotlin.math.abs

// Minimal mode's two lists (#40), after Niagara: the favorites home opens
// on, and every app A-Z, a touch on the letters, a swipe up or the All apps
// link away. Back, the home button or a pull down from the top of the list
// return to the favorites. The recent apps, where wanted, are on the first
// with them. With neither it is every app, always. A touch and hold on empty
// space opens the Customize page.
//
// The first list up leaves room at its top for the header (the clock and the
// widgets), which goes up and off with it as it scrolls, so the names get
// the whole screen. Every app, when it isn't the first, has no header: that
// slides away as the list comes in.
internal class MinimalLists(private val binding: ActivityLauncherBinding, onEmptyHeld: () -> Unit) {

    // Off, with animations: a list and the header are at once in place.
    var animated = true

    private val list = binding.minimalList
    private val favorites = binding.minimalFavorites
    private val header = binding.minimalHeader
    private val lead = LetterScroll.leadPx(list.context)
    private val rise = RISE_DP * list.resources.displayMetrics.density
    private var hasFavorites = false
    private var showsAll = true
    private var headerHeight = 0

    // The header on its way from where a change of list found it (`from`)
    // to where that list has it: 1 once there.
    private var from = 0f
    private var arrived = 1f
    private var change: ValueAnimator? = null

    private val shown: RecyclerView get() = if (showsAll) list else favorites

    init {
        binding.minimalAlphabet.onTouched = ::showAll
        binding.minimalAllApps.setOnClickListener { showAll() }
        favorites.addOnItemTouchListener(ListPull(favorites, up = true, onEmptyHeld, ::showAll))
        list.addOnItemTouchListener(ListPull(list, up = false, onEmptyHeld) { showFavorites() })
        header.list = { shown }
        binding.minimalHome.header = header
        binding.minimalHome.onHeaderHeight = {
            headerHeight = it
            makeRoom()
        }
        for (each in listOf(list, favorites)) {
            each.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = follow()
            })
            each.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> follow() }
        }
    }

    fun setFavorites(any: Boolean) {
        if (any == hasFavorites) return
        hasFavorites = any
        // The first favorite, added from the list, leaves the list up.
        if (!any) showsAll = true
        place()
        makeRoom()
    }

    fun showAll() {
        if (showsAll) return
        showsAll = true
        place()
        enter(rise)
    }

    // True if that changed what shows, or brought the header back. At once
    // as home is first made.
    fun showFavorites(atOnce: Boolean = false): Boolean {
        val scrolled = header.translationY < 0f
        list.stopScroll()
        favorites.stopScroll()
        toTop(list)
        toTop(favorites)
        if (!hasFavorites || !showsAll) return scrolled
        showsAll = false
        place()
        enter(-rise, atOnce)
        return true
    }

    private fun place() {
        // Invisible rather than gone: laid out, it is there at once under
        // a finger on the letters.
        list.isInvisible = !showsAll
        favorites.isVisible = !showsAll
        binding.minimalAllApps.isVisible = !showsAll
    }

    // The list now up comes in from `start` as the header goes to its place.
    private fun enter(start: Float, atOnce: Boolean = false) {
        change?.cancel()
        from = header.translationY
        val coming = shown
        if (atOnce || !animated) {
            settle(coming, 1f, start)
            return
        }
        change = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = CHANGE_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { settle(coming, it.animatedValue as Float, start) }
            doOnEnd { settle(coming, 1f, start) }
            start()
        }
    }

    private fun settle(coming: RecyclerView, share: Float, start: Float) {
        arrived = share
        coming.translationY = start * (1f - share)
        coming.alpha = share
        follow()
    }

    // Each list's top: under the header where it scrolls with it. One at its
    // top stays there.
    private fun makeRoom() {
        for (each in listOf(list, favorites)) {
            val top = if (each === list && hasFavorites) lead else headerHeight
            if (each.paddingTop == top) continue
            val atTop = headerOver(each) == 0
            each.updatePadding(top = top)
            if (atTop) toTop(each)
        }
    }

    private fun toTop(each: RecyclerView) {
        (each.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(0, 0)
    }

    // The header where the list up has it.
    private fun follow() {
        val to = if (showsAll && hasFavorites) -headerHeight else headerOver(shown)
        header.translationY = from + (to - from) * arrived
        // Solid till it is mostly off, and gone once the names are at the top.
        val gone = -header.translationY / (headerHeight - lead).coerceAtLeast(1)
        header.alpha = ((1f - gone) / FADE_SHARE).coerceIn(0f, 1f)
        header.isInvisible = gone >= 1f
    }

    // How far up a list has scrolled the header, 0 down to its height.
    private fun headerOver(each: RecyclerView): Int {
        val first = each.layoutManager?.findViewByPosition(0)
        return when {
            each.isEmpty() -> 0
            first == null -> -headerHeight
            else -> (first.top - each.paddingTop).coerceIn(-headerHeight, 0)
        }
    }

    private companion object {
        const val RISE_DP = 72f

        // It fades over the last of its way up.
        const val FADE_SHARE = 0.3f
        const val CHANGE_MS = 220L
    }
}

// A pull on a list past its end: up from its last row, or down from its
// first. It only watches, so the list scrolls as ever. A press held on no
// row goes to `onEmptyHeld`.
private class ListPull(
    private val list: RecyclerView,
    private val up: Boolean,
    private val onEmptyHeld: () -> Unit,
    private val onPull: () -> Unit
) : RecyclerView.SimpleOnItemTouchListener() {

    private val far = PULL_DP * list.resources.displayMetrics.density
    private var downX = 0f
    private var downY = 0f
    private var atEnd = false
    private val holds = GestureDetector(
        list.context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onLongPress(event: MotionEvent) {
                if (list.findChildViewUnder(event.x, event.y) == null) onEmptyHeld()
            }
        }
    )

    override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
        holds.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x
                downY = e.y
                // From where the press began: a scroll that reaches the end
                // stops there, and the next pull goes past it.
                atEnd = !list.canScrollVertically(if (up) 1 else -1)
            }
            MotionEvent.ACTION_MOVE -> if (atEnd && pulled(e)) {
                atEnd = false
                onPull()
            }
        }
        return false
    }

    private fun pulled(e: MotionEvent): Boolean {
        val along = if (up) downY - e.y else e.y - downY
        return along > far && along > abs(e.x - downX)
    }

    private companion object {
        const val PULL_DP = 56f
    }
}
