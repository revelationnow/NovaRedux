package com.novaredux.launcher.ui.tile

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.novaredux.launcher.R
import com.novaredux.launcher.data.ContainerType
import com.novaredux.launcher.data.ItemType
import com.novaredux.launcher.data.LaunchableApp
import com.novaredux.launcher.data.LauncherItem
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.databinding.ActivityLauncherBinding
import com.novaredux.launcher.databinding.ViewTileAppsBinding
import com.novaredux.launcher.modes.tile.TileGrid
import com.novaredux.launcher.modes.tile.TileMode
import com.novaredux.launcher.ui.LauncherUiState
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.TouchTrace
import com.novaredux.launcher.ui.minimal.MinimalAppsAdapter
import com.novaredux.launcher.ui.theme.ThemeEngine
import java.text.Collator

// Tile mode's Start (#41), after Windows Phone: the home screen's items as
// flat tiles in a scrolling grid four squares across (TileGrid), each in the
// accent colour or its app's own, the icon in the middle and the name at the
// bottom left; a swipe left is every app A-Z. It goes over the home pages,
// which it hides and leaves as they are. A tap opens a tile as its home icon
// would, a hold offers its sizes and the home icon's own menu.
class TileHome(
    private val binding: ActivityLauncherBinding,
    private val viewModel: LauncherViewModel,
    private val host: Host
) {

    // What the activity does for it.
    interface Host {
        fun icon(item: LauncherItem, onLate: () -> Unit): Drawable?

        fun label(item: LauncherItem): String

        // The item's newest notification, for a wide live tile.
        fun liveText(item: LauncherItem): String?

        fun open(view: View, item: LauncherItem)

        fun menu(view: View, item: LauncherItem)

        fun launch(view: View, app: LaunchableApp)

        fun appMenu(view: View, app: LaunchableApp)
    }

    private val context = binding.root.context
    private val density = context.resources.displayMetrics.density
    private val gap = (GAP_DP * density).toInt()
    private val grid = TileGridLayout(context, gap).apply {
        val side = (SIDE_DP * density).toInt()
        setPadding(side, side, side, side)
    }
    // Under the tiles, as on Windows Phone: the way to every app, beside
    // the swipe left.
    private val allApps = TextView(context).apply {
        id = R.id.tileAllApps
        setText(R.string.tile_all_apps)
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, ALL_APPS_SP)
        gravity = Gravity.CENTER_VERTICAL or Gravity.END
        minHeight = (TOUCH_DP * density).toInt()
        val side = (SIDE_DP * density).toInt()
        setPadding(side, 0, side, 0)
        setOnClickListener { binding.tilePager.setCurrentItem(1, true) }
    }
    private val start = ScrollView(context).apply {
        id = R.id.tileStart
        isFillViewport = true
        isVerticalScrollBarEnabled = false
        clipToPadding = false
        val column = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            addView(grid, ViewGroup.LayoutParams(MATCH, WRAP))
            addView(allApps, ViewGroup.LayoutParams(MATCH, WRAP))
        }
        addView(column, ViewGroup.LayoutParams(MATCH, WRAP))
    }
    private val apps = ViewTileAppsBinding.inflate(LayoutInflater.from(context))
    private val adapter = MinimalAppsAdapter(
        viewModel.appCatalog(), { icon, _ -> icon }, host::launch, host::appMenu
    )
    private val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
    private val appColors = mutableMapOf<String, Int>()
    private var shown: Any? = null
    private var shownApps: List<LaunchableApp>? = null

    val isShowing: Boolean get() = binding.tileHome.isVisible

    init {
        apps.tileAppsList.layoutManager = LinearLayoutManager(context)
        apps.tileAppsList.adapter = adapter
        apps.tileAppsScroller.attach(apps.tileAppsList, apps.tileAppsBubble)
        apps.tileAppsScroller.sections = { adapter.sections() }
        binding.tilePager.adapter = Pages(listOf(start, apps.root))
        // Both pages laid out from the start: on the emulator a quick swipe
        // dragged Start but settled back on it while the list was still to
        // be made, where a slow one turned.
        binding.tilePager.offscreenPageLimit = 1
        trace()
        ViewCompat.setOnApplyWindowInsetsListener(binding.tileHome) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right)
            start.updatePadding(bottom = bars.bottom)
            apps.tileAppsList.updatePadding(bottom = bars.bottom)
            insets
        }
    }

    // With the touch trace on (TouchTrace), how Start turns to the list.
    // The listener only watches: it takes no touch, so needs no click.
    @SuppressLint("ClickableViewAccessibility")
    private fun trace() {
        binding.tilePager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageScrollStateChanged(state: Int) =
                TouchTrace.log { "tiles: pager state $state on page ${binding.tilePager.currentItem}" }

            override fun onPageSelected(position: Int) = TouchTrace.log { "tiles: page $position" }
        })
        start.setOnTouchListener { _, event ->
            TouchTrace.log { "tiles: start ${MotionEvent.actionToString(event.action)} ${event.x.toInt()}" }
            false
        }
    }

    fun onState(state: LauncherUiState) {
        val prefs = state.prefs
        val on = TileMode.on(prefs)
        binding.tileHome.isVisible = on
        if (on) binding.workspacePager.isInvisible = true
        if (!on) return
        val items = tiles(state)
        val more = prefs.more
        val accent = ThemeEngine.accentColor(context, prefs.accentColor)
        val square = grid.squareFor(context.resources.displayMetrics.widthPixels)
        val look = Look(accent, more.modeTileAppColors, more.modeTileLive, square)
        val wanted = listOf(items, more.modeTileSizes, look, state.iconGeneration)
        if (wanted != shown) {
            shown = wanted
            build(items, TileGrid.sizes(more.modeTileSizes), look)
        }
        adapter.style(icons = true, textColor = Color.WHITE, shadow = true)
        val list = viewModel.visibleApps().sortedWith { a, b -> collator.compare(a.label, b.label) }
        if (list != shownApps) {
            shownApps = list
            adapter.submitList(list)
        }
    }

    // The home screen's items in reading order, pages first, then the dock;
    // widgets and what is inside folders stay out.
    private fun tiles(state: LauncherUiState): List<LauncherItem> {
        val items = state.model.items.filter { it.itemType != ItemType.WIDGET }
        val home = items.filter { it.container == ContainerType.WORKSPACE }
            .sortedWith(compareBy({ it.page }, { it.cellY }, { it.cellX }))
        val dock = items.filter { it.container == ContainerType.DOCK }
            .sortedWith(compareBy({ it.page }, { it.cellX }))
        return home + dock
    }

    // How the tiles look: the accent, or each app's own colour; whether a
    // wide tile shows its newest notification; a square's side.
    private data class Look(val accent: Int, val ownColors: Boolean, val live: Boolean, val square: Int)

    private fun build(items: List<LauncherItem>, sizes: Map<String, TileGrid.Size>, look: Look) {
        grid.removeAllViews()
        val each = items.map { sizes[it.id] ?: TileGrid.Size.MEDIUM }
        TileGrid.pack(each).forEachIndexed { index, place ->
            grid.addView(tile(items[index], each[index], look), TileGridLayout.Params(place, each[index]))
        }
    }

    private fun tile(item: LauncherItem, size: TileGrid.Size, look: Look): View {
        val frame = FrameLayout(context)
        val label = host.label(item)
        val icon = ImageView(context)
        fun paint(drawable: Drawable?) {
            icon.setImageDrawable(drawable)
            val color = if (look.ownColors && drawable != null) appColor(item.id, drawable) else look.accent
            frame.background = GradientDrawable().apply {
                setColor(color)
                cornerRadius = CORNER_DP * density
            }
        }
        paint(host.icon(item) { paint(host.icon(item) {}) })
        val iconSize = (look.square * if (size == TileGrid.Size.SMALL) SMALL_ICON else ICON).toInt()
        frame.addView(icon, FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER))
        if (size != TileGrid.Size.SMALL) {
            frame.addView(text(label, LABEL_SP, 1), corner(Gravity.BOTTOM or Gravity.START))
        }
        val news = if (look.live && size == TileGrid.Size.WIDE) host.liveText(item) else null
        if (news != null) {
            icon.updateLayoutParams(iconSize, Gravity.CENTER_VERTICAL or Gravity.END)
            frame.addView(text(news, NEWS_SP, NEWS_LINES), corner(Gravity.TOP or Gravity.START))
        }
        frame.contentDescription = label
        frame.foreground = ripple()
        frame.setOnClickListener { host.open(it, item) }
        frame.setOnLongClickListener {
            tileMenu(it, item, size)
            true
        }
        return frame
    }

    // The theme's touch ripple, over the tile's colour.
    private fun ripple(): Drawable? {
        val value = TypedValue()
        context.theme.resolveAttribute(android.R.attr.selectableItemBackground, value, true)
        return ContextCompat.getDrawable(context, value.resourceId)
    }

    private fun text(value: String, sp: Float, lines: Int) = TextView(context).apply {
        text = value
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        maxLines = lines
        ellipsize = android.text.TextUtils.TruncateAt.END
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun corner(gravity: Int): FrameLayout.LayoutParams {
        val inset = (TEXT_INSET_DP * density).toInt()
        return FrameLayout.LayoutParams(WRAP, WRAP, gravity).apply { setMargins(inset, inset, inset, inset) }
    }

    private fun ImageView.updateLayoutParams(size: Int, gravity: Int) {
        layoutParams = FrameLayout.LayoutParams(size, size, gravity).apply {
            marginEnd = (TEXT_INSET_DP * density).toInt()
        }
    }

    // Small, Medium or Wide, and the home icon's own menu.
    private fun tileMenu(anchor: View, item: LauncherItem, size: TileGrid.Size) {
        val labels = mapOf(
            TileGrid.Size.SMALL to R.string.tile_small,
            TileGrid.Size.MEDIUM to R.string.tile_medium,
            TileGrid.Size.WIDE to R.string.tile_wide
        )
        PopupMenu(context, anchor).apply {
            labels.entries.forEachIndexed { index, (option, title) ->
                menu.add(0, index, index, title).apply {
                    isCheckable = true
                    isChecked = option == size
                }
            }
            menu.add(0, MORE, labels.size, R.string.tile_more)
            setOnMenuItemClickListener { picked ->
                val option = labels.keys.elementAtOrNull(picked.itemId)
                if (option == null) {
                    host.menu(anchor, item)
                } else {
                    val raw = viewModel.state.value.prefs.more.modeTileSizes
                    viewModel.set(Pref.modeTileSizes, TileGrid.withSize(raw, item.id, option))
                }
                true
            }
        }.show()
    }

    // The icon's own colour: its pixels averaged, darkened if need be so
    // white reads on it.
    private fun appColor(key: String, icon: Drawable): Int = appColors.getOrPut(key) {
        val bitmap = createBitmap(SAMPLE, SAMPLE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        icon.copyBounds().let { bounds ->
            icon.setBounds(0, 0, SAMPLE, SAMPLE)
            icon.draw(canvas)
            icon.bounds = bounds
        }
        var red = 0L
        var green = 0L
        var blue = 0L
        var count = 0
        for (x in 0 until SAMPLE) for (y in 0 until SAMPLE) {
            val pixel = bitmap[x, y]
            if (Color.alpha(pixel) < OPAQUE) continue
            red += Color.red(pixel)
            green += Color.green(pixel)
            blue += Color.blue(pixel)
            count++
        }
        bitmap.recycle()
        if (count == 0) return@getOrPut Color.DKGRAY
        val hsv = FloatArray(HSV)
        Color.RGBToHSV((red / count).toInt(), (green / count).toInt(), (blue / count).toInt(), hsv)
        hsv[VALUE] = hsv[VALUE].coerceAtMost(MAX_VALUE)
        Color.HSVToColor(hsv)
    }

    // Start and the app list, the two pages.
    private class Pages(private val pages: List<View>) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = pages.size

        override fun getItemViewType(position: Int) = position

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val page = pages[viewType]
            (page.parent as? ViewGroup)?.removeView(page)
            page.layoutParams = ViewGroup.LayoutParams(MATCH, MATCH)
            return object : RecyclerView.ViewHolder(page) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
    }

    private companion object {
        const val GAP_DP = 6
        const val SIDE_DP = 12
        const val CORNER_DP = 2f
        const val TEXT_INSET_DP = 8
        const val ICON = 0.5f
        const val SMALL_ICON = 0.6f
        const val LABEL_SP = 13f
        const val NEWS_SP = 14f
        const val NEWS_LINES = 3
        const val MORE = 99
        const val SAMPLE = 16
        const val OPAQUE = 200
        const val MAX_VALUE = 0.7f
        const val HSV = 3
        const val VALUE = 2
        const val ALL_APPS_SP = 16f
        const val TOUCH_DP = 48
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
