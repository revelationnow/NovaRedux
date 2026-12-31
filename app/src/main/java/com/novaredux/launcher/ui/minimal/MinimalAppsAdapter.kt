package com.novaredux.launcher.ui.minimal

import android.animation.ObjectAnimator
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.novaredux.launcher.R
import com.novaredux.launcher.data.AppCatalog
import com.novaredux.launcher.data.IconThread
import com.novaredux.launcher.data.LaunchableApp
import com.novaredux.launcher.databinding.ItemMinimalAppBinding
import com.novaredux.launcher.modes.minimal.MinimalFavorites
import com.novaredux.launcher.ui.FastScrollMath
import com.novaredux.launcher.ui.LabelSections
import com.novaredux.launcher.ui.dp

// Minimal mode's list (#40): every app by name, A-Z, with its icon unless
// turned off. Icons bind as the drawer's do: a cached one at once, a missing
// one rendered on the icon thread.
internal class MinimalAppsAdapter(
    private val appCatalog: AppCatalog,
    private val decorateIcon: (Drawable?, LaunchableApp) -> Drawable?,
    private val onClick: (View, LaunchableApp) -> Unit,
    private val onLongPress: (View, LaunchableApp) -> Unit
) : ListAdapter<LaunchableApp, MinimalAppsAdapter.Holder>(Same) {

    // How the rows are drawn: the icon's size in dp, 0 for none, and the
    // name's size in sp, font and colour.
    data class Style(
        val iconDp: Int = ICON_DP,
        val textSp: Int = TEXT_SP,
        val font: Typeface = Typeface.DEFAULT,
        val textColor: Int = Color.WHITE,
        val shadow: Boolean = true
    )

    private var style = Style()

    fun style(style: Style) {
        if (style == this.style) return
        this.style = style
        notifyItemRangeChanged(0, itemCount)
    }

    // The letter a finger is on, down the edge: its apps stand out, the rest
    // faint, which tells them apart where the list has no further to go.
    // Null for all of them as they are.
    var letter: String? = null
        set(value) {
            if (value == field) return
            field = value
            notifyItemRangeChanged(0, itemCount, LETTER)
        }

    // Each letter's first app, for the letters down the edge.
    fun sections(): List<FastScrollMath.Section> =
        FastScrollMath.sections(currentList.mapIndexed { index, app -> index to LabelSections.of(app.label) })

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemMinimalAppBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    override fun onBindViewHolder(holder: Holder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty() && payloads.all { it == LETTER }) {
            holder.fadeTo(strength(getItem(position)))
        } else {
            holder.show(strength(getItem(position)))
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    private fun strength(app: LaunchableApp): Float =
        if (letter == null || LabelSections.of(app.label) == letter) 1f else FAINT

    inner class Holder(private val binding: ItemMinimalAppBinding) : RecyclerView.ViewHolder(binding.root) {
        // Its own animator: the list cancels a view's animate() as it takes
        // a changed row in, which left the fade wherever it had got to.
        private val fade = ObjectAnimator.ofFloat(binding.root, View.ALPHA, 1f).setDuration(FADE_MS)

        fun fadeTo(alpha: Float) {
            fade.cancel()
            if (itemView.alpha == alpha) return
            fade.setFloatValues(itemView.alpha, alpha)
            fade.start()
        }

        fun show(alpha: Float) {
            fade.cancel()
            itemView.alpha = alpha
        }

        fun bind(app: LaunchableApp) {
            val name = binding.minimalAppName
            name.text = app.label
            name.setTextColor(style.textColor)
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, style.textSp.toFloat())
            name.typeface = style.font
            MinimalShadow.apply(name, style.shadow)
            val icon = binding.minimalAppIcon
            icon.isVisible = style.iconDp > 0
            if (style.iconDp > 0) {
                val size = icon.context.dp(style.iconDp)
                if (icon.layoutParams.width != size) icon.updateLayoutParams { width = size; height = size }
                bindIcon(icon, app)
            }
            binding.root.contentDescription = app.label
            binding.root.setOnClickListener { onClick(it, app) }
            binding.root.setOnLongClickListener {
                onLongPress(it, app)
                true
            }
        }
    }

    private fun bindIcon(view: ImageView, app: LaunchableApp) {
        val key = keyOf(app)
        val cached = appCatalog.cachedIcon(app)
        if (cached != null) {
            view.setTag(R.id.tag_icon_app, key)
            view.setImageDrawable(decorateIcon(cached, app))
            return
        }
        if (view.getTag(R.id.tag_icon_app) != key) view.setImageDrawable(null)
        view.setTag(R.id.tag_icon_app, key)
        IconThread.render(appCatalog, app) { icon ->
            if (view.getTag(R.id.tag_icon_app) == key) {
                view.setImageDrawable(decorateIcon(appCatalog.cachedIcon(app) ?: icon, app))
            }
        }
    }

    private object Same : DiffUtil.ItemCallback<LaunchableApp>() {
        override fun areItemsTheSame(old: LaunchableApp, new: LaunchableApp) = keyOf(old) == keyOf(new)
        override fun areContentsTheSame(old: LaunchableApp, new: LaunchableApp) = old == new
    }

    companion object {
        // As the row's layout has them.
        const val ICON_DP = 32
        const val TEXT_SP = 22

        private const val LETTER = "letter"
        private const val FAINT = 0.35f
        private const val FADE_MS = 90L

        private fun keyOf(app: LaunchableApp) = MinimalFavorites.key(app)
    }
}
