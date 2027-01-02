package com.novaredux.launcher.ui.minimal

import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.view.doOnNextLayout
import androidx.core.view.isInvisible
import androidx.core.view.isNotEmpty
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.RecyclerView
import com.novaredux.launcher.databinding.ActivityLauncherBinding
import kotlin.math.abs

// How Minimal mode's list moves (#40), after Niagara. It is one list: the
// favorites and recent apps home opens on, then every app A-Z, so a swipe
// runs from one to the other and back under the finger. The header (the
// clock and the widgets) goes up and off with its first rows, and the search
// button and the letters, which start under the widgets, go up with it. The All apps
// link stays at the foot of the screen over the favorites, then goes up as
// the title of every app.
//
// Every app is also a tap on that link or a touch on the letters away. Back
// and the home button go to the favorites as they were left, widgets
// scrolled away or not, and from there to the top. A touch and hold on empty
// space opens the Customize page.
internal class MinimalLists(
    private val binding: ActivityLauncherBinding,
    private val page: MinimalPage,
    onEmptyHeld: () -> Unit
) {

    // Off, with animations: the list is at once where it goes.
    var animated = true

    private val list = binding.minimalList
    private val header = binding.minimalHeader
    private val foot = binding.minimalFoot
    private val lead = LetterScroll.leadPx(list.context)
    private var sizes = Sizes()

    // How far down the favorites were when last left at rest.
    private var left = 0

    // As far down as still counts as the favorites: till every app has half
    // the screen. With nothing ahead of every app, while the header shows.
    private val firstEnds: Int
        get() = if (page.hasFirst) {
            list.paddingTop + page.rows.start(page.rows.apps) - sizes.list / 2
        } else {
            sizes.header
        }

    private val onFirst: Boolean get() = (page.offset ?: 0) < firstEnds

    init {
        binding.minimalAlphabet.onTouched = ::leave
        binding.minimalAllApps.setOnClickListener {
            leave()
            go(list.paddingTop + page.rows.start(page.rows.apps) - lead)
        }
        list.addOnItemTouchListener(EmptyHold(list, { page.endRow }, onEmptyHeld))
        header.list = { list }
        foot.list = { list }
        binding.minimalHome.header = header
        binding.minimalHome.foot = foot
        binding.minimalHome.onSizes = { room, top, end -> fit(Sizes(room, top, end)) }
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = follow()

            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) remember()
            }
        })
        list.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> follow() }
    }

    // Changes what the list holds: `change` is given what to call as each
    // part of it is in. The favorites stay where they are on screen, rather
    // than follow a row that moved.
    fun update(hasFirst: Boolean, change: (() -> Unit) -> Unit) {
        val at = page.offset ?: 0
        val stay = onFirst && list.scrollState == RecyclerView.SCROLL_STATE_IDLE
        page.hasFirst = hasFirst
        foot.isVisible = hasFirst
        change {
            page.refresh(sizes.list - sizes.header, sizes.foot)
            if (stay && list.scrollState == RecyclerView.SCROLL_STATE_IDLE) page.hold(at)
        }
    }

    // To the favorites as they were left, then, with `toTop`, to the top:
    // true if that moved anything.
    fun showFavorites(toTop: Boolean, atOnce: Boolean): Boolean {
        list.stopScroll()
        val now = page.offset ?: 0
        val to = when {
            !onFirst -> if (page.hasFirst) left.coerceIn(0, firstEnds) else 0
            toTop -> 0
            else -> now
        }
        if (to == now) return false
        left = to
        go(to, atOnce)
        return true
    }

    private fun leave() {
        list.stopScroll()
        remember()
    }

    private fun remember() {
        if (onFirst) left = page.offset ?: 0
    }

    // A long way is cut to its last screen.
    private fun go(to: Int, atOnce: Boolean = false) {
        val way = to - (page.offset ?: to)
        when {
            atOnce || !animated -> page.jump(to)
            abs(way) <= list.height -> glide(way)
            else -> {
                page.jump(if (way > 0) to - list.height else to + list.height)
                list.doOnNextLayout { glide(to - (page.offset ?: to)) }
            }
        }
    }

    private fun glide(way: Int) = list.smoothScrollBy(0, way, DecelerateInterpolator(), GLIDE_MS)

    // Each part's size is known, ahead of the list's own: it leaves room for
    // the header. A list at its top stays there.
    private fun fit(now: Sizes) {
        if (now == sizes) return
        val atTop = (page.offset ?: 0) == 0
        sizes = now
        list.updatePadding(top = now.header)
        page.refresh(now.list - now.header, now.foot)
        if (atTop) page.jump(0)
    }

    // The header and the link where the list has them.
    private fun follow() {
        val manager = list.layoutManager ?: return
        header.translationY = -(page.offset ?: 0).coerceIn(0, sizes.header).toFloat()
        // Solid till it is mostly off, and gone once the names are at the top.
        val gone = -header.translationY / (sizes.header - lead).coerceAtLeast(1)
        header.alpha = ((1f - gone) / FADE_SHARE).coerceIn(0f, 1f)
        header.isInvisible = gone >= 1f
        // The search button and the letters start under the widgets, and
        // take the edge over as those go up.
        val widgets = binding.minimalWidgets.isNotEmpty()
        val under = if (widgets) (sizes.header + header.translationY.toInt()).coerceAtLeast(0) else 0
        binding.minimalSearch.translationY = under.toFloat()
        binding.minimalAlphabet.startAt = under
        if (page.hasFirst) followEnd(manager.findViewByPosition(page.endRow)) else list.cover(0, 0)
    }

    // `end` is the clear space the link goes up with, if it is on screen.
    private fun followEnd(end: View?) {
        val past = (page.offset ?: 0) > page.rows.start(page.rows.apps)
        val below = when {
            end != null -> end.bottom - list.height
            past -> -list.height
            else -> list.height
        }
        foot.translationY = below.coerceAtMost(0).toFloat()
        foot.isInvisible = end == null && past
        list.cover(sizes.foot, below)
    }

    // The list's height, and those of what lies over its top and foot.
    private data class Sizes(val list: Int = 0, val header: Int = 0, val foot: Int = 0)

    private companion object {
        // The header fades over the last of its way up.
        const val FADE_SHARE = 0.3f
        const val GLIDE_MS = 280
    }
}

// A press held on no name. It only watches, so the list scrolls as ever.
private class EmptyHold(
    private val list: RecyclerView,
    private val space: () -> Int,
    private val onHeld: () -> Unit
) : RecyclerView.SimpleOnItemTouchListener() {

    private val holds = GestureDetector(
        list.context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onLongPress(event: MotionEvent) {
                val row = list.findChildViewUnder(event.x, event.y)
                if (row == null || list.getChildAdapterPosition(row) == space()) onHeld()
            }
        }
    )

    override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
        holds.onTouchEvent(e)
        return false
    }
}
