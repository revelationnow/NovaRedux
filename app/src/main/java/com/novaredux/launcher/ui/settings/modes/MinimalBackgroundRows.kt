package com.novaredux.launcher.ui.settings.modes

import android.content.Context
import android.content.Intent
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.data.PrefWrite
import com.novaredux.launcher.modes.minimal.MinimalBackground
import com.novaredux.launcher.modes.minimal.MinimalLook
import com.novaredux.launcher.runLogged
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.settings.SettingItem
import com.novaredux.launcher.ui.settings.SettingsCatalogue

// What is behind Minimal mode's home (#40), on its Customize page: the
// choice, and what each choice needs.
internal object MinimalBackgroundRows {

    fun rows(
        context: Context,
        viewModel: LauncherViewModel,
        rows: SettingsCatalogue.Rows,
        actions: SettingsCatalogue.Actions
    ): List<SettingItem> = listOf(
        rows.choice(
            R.string.minimal_background, MinimalBackground.entries, { it.more.modeMinimalBackground }, ::nameOf
        ) { picked ->
            val photo = viewModel.state.value.prefs.more.modeMinimalPhoto
            // With no photo yet, one is picked first, which chooses it too.
            if (picked == MinimalBackground.PHOTO && photo.isEmpty()) {
                actions.pickMinimalPhoto()
            } else {
                viewModel.set(Pref.modeMinimalBackground, picked)
            }
        },
        SettingItem.Row(
            R.string.minimal_choose_wallpaper,
            onClick = {
                runLogged("open wallpaper picker") { context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) }
            }
        ).hiddenWhen(unless(MinimalBackground.WALLPAPER)),
        rows.color(
            R.string.minimal_background_color, { it.more.modeMinimalColor }, default = MinimalLook.COLOR
        ) { viewModel.set(Pref.modeMinimalColor, it) }
            .hiddenWhen(unless(MinimalBackground.COLOR, MinimalBackground.GRADIENT)),
        rows.color(
            R.string.minimal_background_color_end, { it.more.modeMinimalColorEnd }, default = MinimalLook.COLOR_END
        ) { viewModel.set(Pref.modeMinimalColorEnd, it) }.hiddenWhen(unless(MinimalBackground.GRADIENT)),
        SettingItem.Row(R.string.minimal_choose_photo, onClick = { actions.pickMinimalPhoto() })
            .hiddenWhen(unless(MinimalBackground.PHOTO)),
        SettingItem.Slider(
            R.string.minimal_dim, min = 0, max = Pref.MINIMAL_DIM_MAX, step = DIM_STEP,
            get = { it.more.modeMinimalDim },
            set = { viewModel.set(Pref.modeMinimalDim, it) },
            display = { context.getString(R.string.opacity_percent, it) }
        ).hiddenWhen(unless(MinimalBackground.WALLPAPER, MinimalBackground.PHOTO))
    )

    // A photo picked and saved: it is the background from here on.
    fun photoPicked(stamp: String): List<PrefWrite<*>> = listOf(
        PrefWrite(Pref.modeMinimalPhoto, stamp),
        PrefWrite(Pref.modeMinimalBackground, MinimalBackground.PHOTO)
    )

    private fun nameOf(background: MinimalBackground): Int = when (background) {
        MinimalBackground.WALLPAPER -> R.string.minimal_background_wallpaper
        MinimalBackground.COLOR -> R.string.minimal_background_plain
        MinimalBackground.GRADIENT -> R.string.minimal_background_gradient
        MinimalBackground.PHOTO -> R.string.minimal_background_photo
    }

    // Hidden unless the background is one of these.
    private fun unless(vararg backgrounds: MinimalBackground): (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
        SettingItem.HiddenBy(R.string.minimal_background, SettingItem.HiddenBy.Needs.OTHER)
            .takeIf { prefs.more.modeMinimalBackground !in backgrounds }
    }

    private const val DIM_STEP = 5
}
