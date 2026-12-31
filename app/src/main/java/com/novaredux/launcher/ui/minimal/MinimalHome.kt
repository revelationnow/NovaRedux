package com.novaredux.launcher.ui.minimal

import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LaunchableApp
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.databinding.ActivityLauncherBinding
import com.novaredux.launcher.modes.minimal.MinimalMode
import com.novaredux.launcher.modes.tile.TileMode
import com.novaredux.launcher.ui.LabelFont
import com.novaredux.launcher.ui.LabelStyler
import com.novaredux.launcher.ui.LauncherUiState
import com.novaredux.launcher.ui.LauncherViewModel
import java.text.Collator

// Minimal mode's home (#40), after Niagara Launcher: a clock (unless turned
// off) and its stack of widgets at the top, then every app the drawer would
// show, A-Z by name, with the wave alphabet down the edge and a search button
// over it. It goes over the home pages, which it hides and leaves as they
// are. A tap opens an app, a touch and hold its menu (the drawer's, without
// the drag to home); a touch and hold on the clock or a widget opens a menu
// of its own (MinimalWidgetArea). The activity hands every touch on the home
// screen to it while it shows: no home gestures, so a swipe scrolls the list.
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
    private val widgets = MinimalWidgetArea(binding.minimalWidgets, viewModel, host)
    private val clock = MinimalClock(binding.minimalTime, binding.minimalDate) { widgets.clockMenu(it) }
    private val searchGlyph = binding.root.resources.let {
        val size = (GLYPH_DP * it.displayMetrics.density).toInt()
        GlyphDrawable(it.getString(R.string.glyph_search), GLYPH_VIEWPORT, size)
    }
    private val backdrop = MinimalBackdrop(binding.minimalHome)
    private var shownApps: List<LaunchableApp>? = null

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
        widgets.show(prefs.more)
        binding.minimalClock.isVisible = prefs.more.modeMinimalClock
        // The link to a first widget while nothing is up there: the clock
        // and each widget offer another when held.
        binding.minimalAddWidget.isVisible = widgets.count == 0 && !prefs.more.modeMinimalClock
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

    private companion object {
        // The search icon's (ic_search's) square, and its size.
        const val GLYPH_VIEWPORT = 24f
        const val GLYPH_DP = 24
    }
}
