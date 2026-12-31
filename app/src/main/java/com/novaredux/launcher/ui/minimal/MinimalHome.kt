package com.novaredux.launcher.ui.minimal

import android.appwidget.AppWidgetHostView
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
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.databinding.ActivityLauncherBinding
import com.novaredux.launcher.modes.minimal.MinimalMode
import com.novaredux.launcher.modes.minimal.MinimalWidgets
import com.novaredux.launcher.modes.tile.TileMode
import com.novaredux.launcher.ui.LabelFont
import com.novaredux.launcher.ui.LabelStyler
import com.novaredux.launcher.ui.LauncherUiState
import com.novaredux.launcher.ui.LauncherViewModel
import java.text.Collator

// Minimal mode's home (#40), after Niagara Launcher: a clock (unless turned
// off) and its widgets at the top, then every app the drawer would show,
// A-Z by name, with the wave alphabet down the edge and a search button
// over it. It goes over the home pages, which it hides and leaves as they
// are. A tap opens an app, a touch and hold its menu (the drawer's, without
// the drag to home); a touch and hold on the clock or a widget offers
// another widget, the clock hidden or back, or the widget's removal. The
// activity hands every touch on the home screen to it while it shows: no
// home gestures, so a swipe scrolls the list.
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

        // NovaRedux's search, from the button over the letters.
        fun search()

        // Settings, on this mode's Customize page.
        fun customize()
    }

    private val adapter = MinimalAppsAdapter(viewModel.appCatalog(), decorateIcon, host::launch, host::appMenu)
    private val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
    private val clock = MinimalClock(binding.minimalTime, binding.minimalDate) { anchor -> clockMenu(anchor) }
    private val searchGlyph = binding.root.resources.let {
        val size = (GLYPH_DP * it.displayMetrics.density).toInt()
        GlyphDrawable(it.getString(R.string.glyph_search), GLYPH_VIEWPORT, size)
    }
    private val backdrop = MinimalBackdrop(binding.minimalHome)
    private var shownApps: List<LaunchableApp>? = null
    private var shownWidgets: String? = null
    private var widgetsShown = 0

    val isShowing: Boolean get() = binding.minimalHome.isVisible

    init {
        binding.minimalList.layoutManager = LinearLayoutManager(binding.root.context)
        binding.minimalList.adapter = adapter
        binding.minimalAlphabet.attach(binding.minimalList)
        binding.minimalAlphabet.sections = { adapter.sections() }
        binding.minimalSearch.setImageDrawable(searchGlyph)
        binding.minimalSearch.setOnClickListener { host.search() }
        binding.minimalAddWidget.setOnClickListener { host.addWidget() }
        val alphabetBottom = binding.minimalAlphabet.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.minimalHome) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right)
            binding.minimalList.updatePadding(bottom = bars.bottom)
            binding.minimalAlphabet.updatePadding(bottom = alphabetBottom + bars.bottom)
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
        dress(prefs)
        val apps = viewModel.visibleApps().sortedWith { a, b -> collator.compare(a.label, b.label) }
        if (apps != shownApps) {
            shownApps = apps
            // The letters once the list has taken the new run.
            adapter.submitList(apps) { binding.minimalAlphabet.refresh() }
        }
        if (prefs.more.modeMinimalWidgets != shownWidgets) {
            shownWidgets = prefs.more.modeMinimalWidgets
            widgetsShown = showWidgets(MinimalWidgets.parse(prefs.more.modeMinimalWidgets))
        }
        binding.minimalClock.isVisible = prefs.more.modeMinimalClock
        // The link to a first widget while nothing is up there: the clock
        // and each widget offer another when held.
        binding.minimalAddWidget.isVisible = widgetsShown == 0 && !prefs.more.modeMinimalClock
    }

    // The wallpaper changed: what is automatic follows it.
    fun onWallpaperChanged() {
        MinimalSkin.forgetWallpaper()
        if (isShowing) dress(viewModel.state.value.prefs)
    }

    // Its background, colours, sizes and font, as Customize has them.
    private fun dress(prefs: LauncherPrefs) {
        val more = prefs.more
        val context = binding.root.context
        backdrop.show(prefs)
        val skin = MinimalSkin.of(context, prefs)
        val font = more.modeMinimalFont
        val face = LabelStyler.typefaceFor(font, context, prefs.labelFontFile)
        adapter.style(
            MinimalAppsAdapter.Style(
                iconDp = if (more.modeMinimalIcons) more.modeMinimalIconSize else 0,
                textSp = more.modeMinimalTextSize,
                font = face, textColor = skin.names, shadow = skin.shadowOn(skin.names)
            )
        )
        binding.minimalAddWidget.setTextColor(skin.names)
        MinimalShadow.apply(binding.minimalAddWidget, skin.shadowOn(skin.names))
        binding.minimalAlphabet.style(skin.letters, skin.shadowOn(skin.letters))
        searchGlyph.style(skin.letters, skin.shadowOn(skin.letters))
        clock.style(
            skin.clock, skin.shadowOn(skin.clock), more.modeMinimalClockStyle, face.takeIf { font != LabelFont.DEFAULT }
        )
    }

    // How many of the widgets could be shown: one whose app is gone isn't.
    private fun showWidgets(entries: List<MinimalWidgets.Entry>): Int {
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
        return shown
    }

    // The widget's own least height, within a quarter of the screen.
    private fun heightOf(view: View): Int {
        val metrics = view.resources.displayMetrics
        val least = (MIN_HEIGHT_DP * metrics.density).toInt()
        val most = metrics.heightPixels / MAX_SHARE
        val wanted = (view as? AppWidgetHostView)?.appWidgetInfo?.minHeight ?: least
        return wanted.coerceIn(least, most.coerceAtLeast(least))
    }

    // A widget's: another, unless there are as many as fit; its removal;
    // and the clock back, while it is hidden.
    private fun widgetMenu(anchor: View, id: Int, count: Int) = showMenu(
        anchor, id,
        buildList {
            if (count < MinimalWidgets.MOST) add(ADD)
            add(REMOVE)
            if (!viewModel.state.value.prefs.more.modeMinimalClock) add(SHOW_CLOCK)
            add(CUSTOMIZE)
        }
    )

    // The clock's: a widget under it, unless there are as many as fit; and
    // the clock hidden (back from a widget's menu, or Settings).
    private fun clockMenu(anchor: View) {
        val count = MinimalWidgets.parse(viewModel.state.value.prefs.more.modeMinimalWidgets).size
        showMenu(anchor, NO_WIDGET, listOfNotNull(ADD.takeIf { count < MinimalWidgets.MOST }, HIDE_CLOCK, CUSTOMIZE))
    }

    private fun showMenu(anchor: View, widget: Int, choices: List<Int>) {
        PopupMenu(anchor.context, anchor).apply {
            choices.forEachIndexed { order, choice -> menu.add(0, choice, order, titleOf(choice)) }
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    ADD -> host.addWidget()
                    REMOVE -> host.removeWidget(widget)
                    CUSTOMIZE -> host.customize()
                    else -> viewModel.set(Pref.modeMinimalClock, item.itemId == SHOW_CLOCK)
                }
                true
            }
        }.show()
    }

    private fun titleOf(choice: Int): Int = when (choice) {
        ADD -> R.string.minimal_add_widget
        REMOVE -> R.string.minimal_remove_widget
        CUSTOMIZE -> R.string.mode_minimal_customize
        SHOW_CLOCK -> R.string.minimal_show_clock
        else -> R.string.minimal_hide_clock
    }

    private companion object {
        const val ADD = 1
        const val REMOVE = 2
        const val SHOW_CLOCK = 3
        const val HIDE_CLOCK = 4
        const val CUSTOMIZE = 5
        const val NO_WIDGET = -1
        const val MIN_HEIGHT_DP = 72
        const val MAX_SHARE = 4
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        // The search icon's (ic_search's) square, and its size.
        const val GLYPH_VIEWPORT = 24f
        const val GLYPH_DP = 24
    }
}
