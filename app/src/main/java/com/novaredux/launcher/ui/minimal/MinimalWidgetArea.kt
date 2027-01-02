package com.novaredux.launcher.ui.minimal

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.graphics.Color
import android.os.Build
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.appcompat.widget.PopupMenu
import com.novaredux.launcher.R
import com.novaredux.launcher.data.MorePrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.modes.minimal.MinimalWidgetSize
import com.novaredux.launcher.modes.minimal.MinimalWidgets
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.StackDots
import com.novaredux.launcher.ui.WidgetStackView

// Minimal mode's widgets (#40), after Niagara's widget stack: one spot at
// the top with up to four in it, one showing and the others a sideways swipe
// away. A touch and hold opens a menu for the one showing; the clock's own
// menu is here too, as it adds to the same stack.
internal class MinimalWidgetArea(
    private val area: FrameLayout,
    private val viewModel: LauncherViewModel,
    private val host: MinimalHome.Host
) {

    // How many show, those waiting for an id among them: a widget whose app
    // is gone isn't counted.
    var count = 0
        private set

    private var shown: Pair<String, Int>? = null
    private var ids: List<Int> = emptyList()
    private var stack: WidgetStackView? = null
    private var dotColor = Color.WHITE

    // The widget last in view, which stays so over a change to the others.
    private var inView = 0

    fun show(more: MorePrefs) {
        val wanted = more.modeMinimalWidgets to more.modeMinimalWidgetHeight
        if (wanted == shown) return
        val first = shown == null
        shown = wanted
        area.removeAllViews()
        val views = MinimalWidgets.parse(more.modeMinimalWidgets).mapNotNull { entry ->
            host.widgetView(entry)?.let { entry.id to it }
        }
        val before = ids
        ids = views.map { it.first }
        count = ids.size
        if (views.isEmpty()) return
        // One just added comes into view; several at once (a backup, the mode
        // turned on) start from the first.
        if (!first) ids.singleOrNull { it !in before }?.let { inView = it }
        val stack = WidgetStackView(area.context)
        this.stack = stack
        stack.dotsBelow = true
        stack.tintDots(dotColor)
        stack.setWidgets(views.map { it.second }, ids.indexOf(inView).coerceAtLeast(0))
        inView = ids[stack.shown]
        stack.onShownChanged = { inView = ids[it] }
        val frame = MinimalWidgetFrame(area.context) { anchor -> widgetMenu(anchor, inView) }
        val height = height(more.modeMinimalWidgetHeight, views.map { it.second })
        frame.addView(stack, FrameLayout.LayoutParams(MATCH_PARENT, height))
        area.addView(frame, FrameLayout.LayoutParams(MATCH_PARENT, height))
    }

    // The dots' colour, over whatever is behind the mode's home.
    fun tint(color: Int) {
        dotColor = color
        stack?.tintDots(color)
    }

    // The height picked, within half the screen; else what the widget that
    // wants most would have on a home screen (MinimalWidgetSize). The dots
    // come on top of it.
    private fun height(pickedDp: Int, views: List<View>): Int {
        val metrics = area.resources.displayMetrics
        val dots = if (views.size > 1) StackDots.heightPx(area.context) else 0
        val screenDp = (metrics.heightPixels / metrics.density).toInt()
        val dp = if (pickedDp > Pref.MINIMAL_WIDGET_AUTO) {
            pickedDp.coerceAtMost(screenDp / 2)
        } else {
            val upright = metrics.heightPixels >= metrics.widthPixels
            views.maxOf { view ->
                // One that waits for its id is sized as the widget to come.
                val info = (view as? AppWidgetHostView)?.appWidgetInfo ?: view.tag as? AppWidgetProviderInfo
                val least = ((info?.minHeight ?: 0) / metrics.density).toInt()
                MinimalWidgetSize.auto(least, rows(info), upright, screenDp)
            }
        }
        return (dp * metrics.density).toInt() + dots
    }

    // The rows a widget asks for, 0 where it doesn't say.
    private fun rows(info: AppWidgetProviderInfo?): Int =
        if (info != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.targetCellHeight else 0

    // A widget's: another, unless there are as many as fit; its place in
    // the stack; its removal; the clock back, while it is hidden.
    private fun widgetMenu(anchor: View, id: Int) {
        val more = viewModel.state.value.prefs.more
        val all = MinimalWidgets.parse(more.modeMinimalWidgets)
        val place = all.indexOfFirst { it.id == id }
        val choices = listOfNotNull(
            Choice.ADD.takeIf { all.size < MinimalWidgets.MOST },
            Choice.EARLIER.takeIf { place > 0 },
            Choice.LATER.takeIf { place in 0 until all.lastIndex },
            Choice.REMOVE,
            Choice.SHOW_CLOCK.takeIf { !more.modeMinimalClock },
            Choice.CUSTOMIZE
        )
        showMenu(anchor, id, choices)
    }

    // The clock's: a widget under it, unless there are as many as fit; and
    // the clock hidden (back from a widget's menu, or Customize).
    fun clockMenu(anchor: View) {
        val room = MinimalWidgets.parse(viewModel.state.value.prefs.more.modeMinimalWidgets).size < MinimalWidgets.MOST
        showMenu(anchor, 0, listOfNotNull(Choice.ADD.takeIf { room }, Choice.HIDE_CLOCK, Choice.CUSTOMIZE))
    }

    private fun showMenu(anchor: View, widget: Int, choices: List<Choice>) {
        PopupMenu(anchor.context, anchor).apply {
            choices.forEach { menu.add(0, it.ordinal, it.ordinal, it.title) }
            setOnMenuItemClickListener { item ->
                run(Choice.entries[item.itemId], widget)
                true
            }
        }.show()
    }

    private fun run(choice: Choice, widget: Int) = when (choice) {
        Choice.ADD -> host.addWidget()
        Choice.EARLIER -> move(widget, -1)
        Choice.LATER -> move(widget, 1)
        Choice.REMOVE -> host.removeWidget(widget)
        Choice.SHOW_CLOCK -> setClock(true)
        Choice.HIDE_CLOCK -> setClock(false)
        Choice.CUSTOMIZE -> host.customize()
    }

    private fun move(widget: Int, by: Int) {
        viewModel.update(Pref.modeMinimalWidgets) { MinimalWidgets.moved(it.more.modeMinimalWidgets, widget, by) }
    }

    private fun setClock(on: Boolean) {
        viewModel.set(Pref.modeMinimalClock, on)
    }

    private enum class Choice(val title: Int) {
        ADD(R.string.minimal_add_widget),
        EARLIER(R.string.minimal_widget_earlier),
        LATER(R.string.minimal_widget_later),
        REMOVE(R.string.minimal_remove_widget),
        SHOW_CLOCK(R.string.minimal_show_clock),
        HIDE_CLOCK(R.string.minimal_hide_clock),
        CUSTOMIZE(R.string.mode_minimal_customize)
    }
}
