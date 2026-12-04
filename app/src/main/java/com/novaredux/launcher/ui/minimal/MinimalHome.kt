package com.novaredux.launcher.ui.minimal

import android.appwidget.AppWidgetHostView
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LaunchableApp
import com.novaredux.launcher.databinding.ActivityLauncherBinding
import com.novaredux.launcher.modes.ModeLayer
import com.novaredux.launcher.modes.minimal.MinimalMode
import com.novaredux.launcher.modes.minimal.MinimalWidgets
import com.novaredux.launcher.modes.tile.TileMode
import com.novaredux.launcher.ui.LauncherUiState
import com.novaredux.launcher.ui.LauncherViewModel
import java.text.Collator

// Minimal mode's home (#40), after Niagara Launcher: its widgets at the
// top, then every app the drawer would show, A-Z by name, with a letter
// strip on the edge. It goes over the home pages, which it hides and
// leaves as they are. A tap opens an app, a touch and hold its menu (the
// drawer's, without the drag to home); a touch and hold on a widget offers
// another or its removal. The activity hands every touch on the home screen
// to it while it shows: no home gestures, so a swipe scrolls the list.
class MinimalHome(
    private val binding: ActivityLauncherBinding,
    private val viewModel: LauncherViewModel,
    decorateIcon: (Drawable?, LaunchableApp) -> Drawable?,
    private val host: Host
) {

    // What the activity does for it.
    interface Host {
        fun launch(view: View, app: LaunchableApp)

        fun appMenu(view: View, app: LaunchableApp)

        // A widget's kept view (the feed cards' kind, which tells the widget
        // its size), or null once its app is gone.
        fun widgetView(id: Int): View?

        fun addWidget()

        fun removeWidget(id: Int)
    }

    private val adapter = MinimalAppsAdapter(viewModel.appCatalog(), decorateIcon, host::launch, host::appMenu)
    private val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
    private var shownApps: List<LaunchableApp>? = null
    private var shownWidgets: String? = null

    val isShowing: Boolean get() = binding.minimalHome.isVisible

    init {
        binding.minimalList.layoutManager = LinearLayoutManager(binding.root.context)
        binding.minimalList.adapter = adapter
        binding.minimalFastScroller.attach(binding.minimalList, binding.minimalFastScrollBubble)
        binding.minimalFastScroller.sections = { adapter.sections() }
        binding.minimalAddWidget.setOnClickListener { host.addWidget() }
        ViewCompat.setOnApplyWindowInsetsListener(binding.minimalHome) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right)
            binding.minimalList.updatePadding(bottom = bars.bottom)
            insets
        }
    }

    fun onState(state: LauncherUiState) {
        val prefs = state.prefs
        // Tile mode's Start shows instead while both are on.
        val on = MinimalMode.on(prefs) && !TileMode.on(prefs)
        binding.minimalHome.isVisible = on
        binding.workspacePager.isInvisible = on
        if (!on) return
        // Over the wallpaper as the home screen's labels are: a mode's own
        // colour on its plain screen, else white with a shadow.
        val onHome = ModeLayer.look(prefs)?.onHome
        val color = onHome ?: Color.WHITE
        adapter.style(prefs.more.modeMinimalIcons, color, shadow = onHome == null)
        binding.minimalAddWidget.setTextColor(color)
        val track = Color.argb(TRACK_ALPHA, Color.red(color), Color.green(color), Color.blue(color))
        binding.minimalFastScroller.setColors(color, track, Color.BLACK)
        val apps = viewModel.visibleApps().sortedWith { a, b -> collator.compare(a.label, b.label) }
        if (apps != shownApps) {
            shownApps = apps
            adapter.submitList(apps)
        }
        if (prefs.more.modeMinimalWidgets != shownWidgets) {
            shownWidgets = prefs.more.modeMinimalWidgets
            showWidgets(MinimalWidgets.parse(prefs.more.modeMinimalWidgets))
        }
    }

    private fun showWidgets(entries: List<MinimalWidgets.Entry>) {
        val area = binding.minimalWidgets
        area.removeAllViews()
        var shown = 0
        for (entry in entries) {
            val view = host.widgetView(entry.id) ?: continue
            (view.parent as? ViewGroup)?.removeView(view)
            val frame = MinimalWidgetFrame(area.context) { anchor -> widgetMenu(anchor, entry.id, entries.size) }
            frame.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, heightOf(view)))
            area.addView(frame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, WRAP))
            shown++
        }
        binding.minimalAddWidget.isVisible = shown == 0
    }

    // The widget's own least height, within a quarter of the screen.
    private fun heightOf(view: View): Int {
        val metrics = view.resources.displayMetrics
        val least = (MIN_HEIGHT_DP * metrics.density).toInt()
        val most = metrics.heightPixels / MAX_SHARE
        val wanted = (view as? AppWidgetHostView)?.appWidgetInfo?.minHeight ?: least
        return wanted.coerceIn(least, most.coerceAtLeast(least))
    }

    private fun widgetMenu(anchor: View, id: Int, count: Int) {
        PopupMenu(anchor.context, anchor).apply {
            if (count < MinimalWidgets.MOST) menu.add(0, ADD, 0, R.string.minimal_add_widget)
            menu.add(0, REMOVE, 1, R.string.minimal_remove_widget)
            setOnMenuItemClickListener { item ->
                if (item.itemId == ADD) host.addWidget() else host.removeWidget(id)
                true
            }
        }.show()
    }

    private companion object {
        const val ADD = 1
        const val REMOVE = 2
        const val MIN_HEIGHT_DP = 72
        const val MAX_SHARE = 4
        const val TRACK_ALPHA = 0x40
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
