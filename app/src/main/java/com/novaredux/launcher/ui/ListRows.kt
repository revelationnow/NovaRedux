package com.novaredux.launcher.ui

import android.util.TypedValue
import android.view.ViewGroup
import com.novaredux.launcher.databinding.ItemDrawerAppRowBinding

// A row of the drawer's list (item_drawer_app_row). With names alone (Calm
// mode) the name starts where the icon would, a little larger, in a shorter
// row: a column of names rather than a list missing its icons. With icons,
// the row as the layout has it. Called after LabelStyler has set the size,
// so the step lands once per bind; the paged style's measure of a row of
// names (DrawerController.nameRowHeightPx) goes through here too.
internal object ListRows {

    fun shape(binding: ItemDrawerAppRowBinding, names: Boolean) {
        val metrics = binding.root.resources.displayMetrics
        val height = if (names) NAME_ROW_DP else ICON_ROW_DP
        binding.root.minimumHeight = (height * metrics.density).toInt()
        (binding.appLabel.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            val start = if (names) 0 else (LABEL_GAP_DP * metrics.density).toInt()
            if (lp.marginStart != start) {
                lp.marginStart = start
                binding.appLabel.layoutParams = lp
            }
        }
        if (names) {
            val step = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, NAME_STEP_SP, metrics)
            binding.appLabel.setTextSize(TypedValue.COMPLEX_UNIT_PX, binding.appLabel.textSize + step)
        }
    }

    // The row's least height with names alone and with icons (the
    // layout's), the gap after an icon (the layout's), and how much larger a
    // name alone reads.
    private const val NAME_ROW_DP = 52
    private const val ICON_ROW_DP = 56
    private const val LABEL_GAP_DP = 16
    private const val NAME_STEP_SP = 2f
}
