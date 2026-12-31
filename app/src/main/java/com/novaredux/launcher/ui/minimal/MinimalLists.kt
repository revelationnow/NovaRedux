package com.novaredux.launcher.ui.minimal

import android.view.GestureDetector
import android.view.MotionEvent
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.novaredux.launcher.databinding.ActivityLauncherBinding
import kotlin.math.abs

// Minimal mode's two lists (#40), after Niagara: the favorites home opens
// on, and every app A-Z, a touch on the letters, a swipe up or the All apps
// link away. Back, the home button or a pull down from the top of the list
// return to the favorites. The recent apps, where wanted, are on the first
// with them. With neither it is every app, always. A touch and hold on empty space opens the Customize page.
internal class MinimalLists(private val binding: ActivityLauncherBinding, onEmptyHeld: () -> Unit) {

    private var hasFavorites = false
    private var showsAll = true

    init {
        val list = binding.minimalList
        val favorites = binding.minimalFavorites
        binding.minimalAlphabet.onTouched = ::showAll
        binding.minimalAllApps.setOnClickListener { showAll() }
        favorites.addOnItemTouchListener(ListPull(favorites, up = true, onEmptyHeld, ::showAll))
        list.addOnItemTouchListener(ListPull(list, up = false, onEmptyHeld) { showFavorites() })
    }

    fun setFavorites(any: Boolean) {
        if (any == hasFavorites) return
        hasFavorites = any
        // The first favorite, added from the list, leaves the list up.
        if (!any) showsAll = true
        place()
    }

    fun showAll() {
        if (showsAll) return
        showsAll = true
        place()
    }

    // True if that changed what shows.
    fun showFavorites(): Boolean {
        if (!hasFavorites || !showsAll) return false
        showsAll = false
        place()
        binding.minimalList.stopScroll()
        binding.minimalList.scrollToPosition(0)
        binding.minimalFavorites.scrollToPosition(0)
        return true
    }

    private fun place() {
        // Invisible rather than gone: laid out, it is there at once under
        // a finger on the letters.
        binding.minimalList.isInvisible = !showsAll
        binding.minimalFavorites.isVisible = !showsAll
        binding.minimalAllApps.isVisible = !showsAll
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
