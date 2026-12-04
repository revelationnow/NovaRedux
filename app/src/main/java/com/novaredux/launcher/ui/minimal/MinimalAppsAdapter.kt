package com.novaredux.launcher.ui.minimal

import android.graphics.Color
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.novaredux.launcher.R
import com.novaredux.launcher.data.AppCatalog
import com.novaredux.launcher.data.IconThread
import com.novaredux.launcher.data.LaunchableApp
import com.novaredux.launcher.databinding.ItemMinimalAppBinding
import com.novaredux.launcher.ui.FastScrollMath
import com.novaredux.launcher.ui.LabelSections

// Minimal mode's list (#40): every app by name, A-Z, with its icon unless
// turned off. Icons bind as the drawer's do: a cached one at once, a missing
// one rendered on the icon thread.
internal class MinimalAppsAdapter(
    private val appCatalog: AppCatalog,
    private val decorateIcon: (Drawable?, LaunchableApp) -> Drawable?,
    private val onClick: (View, LaunchableApp) -> Unit,
    private val onLongPress: (View, LaunchableApp) -> Unit
) : ListAdapter<LaunchableApp, MinimalAppsAdapter.Holder>(Same) {

    private var icons = true
    private var textColor = Color.WHITE
    private var shadow = true

    fun style(icons: Boolean, textColor: Int, shadow: Boolean) {
        if (icons == this.icons && textColor == this.textColor && shadow == this.shadow) return
        this.icons = icons
        this.textColor = textColor
        this.shadow = shadow
        notifyItemRangeChanged(0, itemCount)
    }

    // Each letter's first app, for the fast scroller.
    fun sections(): List<FastScrollMath.Section> =
        FastScrollMath.sections(currentList.mapIndexed { index, app -> index to LabelSections.of(app.label) })

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemMinimalAppBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemMinimalAppBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(app: LaunchableApp) {
            val name = binding.minimalAppName
            name.text = app.label
            name.setTextColor(textColor)
            if (shadow) {
                name.setShadowLayer(SHADOW_RADIUS, 0f, SHADOW_DY, SHADOW)
            } else {
                name.setShadowLayer(0f, 0f, 0f, 0)
            }
            binding.minimalAppIcon.isVisible = icons
            if (icons) bindIcon(binding.minimalAppIcon, app)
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

    private companion object {
        fun keyOf(app: LaunchableApp) = "${app.userSerial}/${app.packageName}/${app.className}"
        const val SHADOW_RADIUS = 4f
        const val SHADOW_DY = 1f
        const val SHADOW = 0x99000000.toInt()
    }
}
