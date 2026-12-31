package com.novaredux.launcher.ui.settings.modes

import android.content.Context
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.modes.minimal.MinimalClockStyle
import com.novaredux.launcher.modes.minimal.MinimalLook
import com.novaredux.launcher.modes.minimal.MinimalWidgets
import com.novaredux.launcher.ui.LauncherViewModel
import com.novaredux.launcher.ui.settings.SettingItem
import com.novaredux.launcher.ui.settings.SettingsCatalogue
import com.novaredux.launcher.ui.settings.SettingsSection
import com.novaredux.launcher.ui.settings.fontLabel

// Minimal mode's Customize page (#40): its background, colours, names,
// icons and clock. Opened from the Modes page, and from the home screen
// itself by a hold on the clock or a widget.
internal object MinimalPage {

    fun section(
        context: Context,
        viewModel: LauncherViewModel,
        rows: SettingsCatalogue.Rows,
        actions: SettingsCatalogue.Actions
    ) = SettingsSection(
        R.string.mode_minimal_customize,
        MinimalBackgroundRows.rows(context, viewModel, rows, actions) + clock(viewModel, rows) +
            widgets(context, viewModel, actions) + colors(context, viewModel, rows) + names(context, viewModel, rows)
    )

    // Automatic until picked: dark or white by the background, or the
    // wallpaper's own colours.
    private fun colors(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows) = listOf(
        SettingItem.Header(R.string.minimal_colors),
        SettingItem.Toggle(
            R.string.minimal_tint,
            get = { it.more.modeMinimalTint },
            set = { viewModel.set(Pref.modeMinimalTint, it) },
            subtitle = R.string.minimal_tint_summary
        ),
        rows.color(
            R.string.minimal_name_color, { it.more.modeMinimalNameColor },
            { colorName(context, it.more.modeMinimalNameColor) }
        ) { viewModel.set(Pref.modeMinimalNameColor, it) },
        rows.color(
            R.string.minimal_clock_color, { it.more.modeMinimalClockColor },
            { colorName(context, it.more.modeMinimalClockColor) }
        ) { viewModel.set(Pref.modeMinimalClockColor, it) },
        rows.color(
            R.string.minimal_letter_color, { it.more.modeMinimalLetterColor },
            { colorName(context, it.more.modeMinimalLetterColor) }
        ) { viewModel.set(Pref.modeMinimalLetterColor, it) }
    )

    private fun names(context: Context, viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows) = listOf(
        SettingItem.Header(R.string.minimal_names),
        SettingItem.Row(
            R.string.minimal_favorites,
            subtitle = { MinimalFavoritesDialog.summary(context, it) },
            onClick = { MinimalFavoritesDialog.show(context, viewModel) }
        ),
        SettingItem.Slider(
            R.string.minimal_recents, min = 0, max = Pref.MINIMAL_RECENTS_MAX,
            get = { it.more.modeMinimalRecents },
            set = { viewModel.set(Pref.modeMinimalRecents, it) },
            display = { if (it == 0) context.getString(R.string.option_none) else it.toString() },
            note = { context.getString(R.string.minimal_recents_note) }
        ),
        SettingItem.Slider(
            R.string.minimal_text_size, min = Pref.MINIMAL_TEXT_MIN, max = Pref.MINIMAL_TEXT_MAX,
            get = { it.more.modeMinimalTextSize },
            set = { viewModel.set(Pref.modeMinimalTextSize, it) },
            display = { context.getString(R.string.label_size_value, it) }
        ),
        SettingItem.Row(
            R.string.minimal_font,
            subtitle = { fontLabel(context, it.more.modeMinimalFont, it) },
            onClick = {
                rows.fontPick(viewModel.state.value.prefs.more.modeMinimalFont) {
                    viewModel.set(Pref.modeMinimalFont, it)
                }
            }
        ),
        SettingItem.Toggle(
            R.string.mode_minimal_icons,
            get = { it.more.modeMinimalIcons },
            set = { viewModel.set(Pref.modeMinimalIcons, it) },
            subtitle = R.string.mode_minimal_icons_summary
        ),
        SettingItem.Slider(
            R.string.icon_size, min = Pref.MINIMAL_ICON_MIN, max = Pref.MINIMAL_ICON_MAX, step = ICON_STEP,
            get = { it.more.modeMinimalIconSize },
            set = { viewModel.set(Pref.modeMinimalIconSize, it) },
            display = { context.getString(R.string.padding_dp_value, it) }
        ).hiddenWhen(needs(R.string.mode_minimal_icons) { it.more.modeMinimalIcons }).nested()
    )

    private fun clock(viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows) = listOf(
        SettingItem.Header(R.string.minimal_clock_widgets),
        SettingItem.Toggle(
            R.string.mode_minimal_clock,
            get = { it.more.modeMinimalClock },
            set = { viewModel.set(Pref.modeMinimalClock, it) },
            subtitle = R.string.mode_minimal_clock_summary
        ),
        rows.choice(
            R.string.minimal_clock_style, MinimalClockStyle.entries, { it.more.modeMinimalClockStyle }, ::styleName
        ) { viewModel.set(Pref.modeMinimalClockStyle, it) }
            .hiddenWhen(needs(R.string.mode_minimal_clock) { it.more.modeMinimalClock }).nested()
    )

    // Added on the home screen, which binds them; moved and removed there.
    private fun widgets(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions) = listOf(
        SettingItem.Row(
            R.string.minimal_add_widget,
            subtitle = { context.getString(R.string.minimal_widgets_summary, count(it), MinimalWidgets.MOST) },
            onClick = { actions.addMinimalWidget() }
        ).blockedWhen(::cantAdd),
        SettingItem.Slider(
            R.string.minimal_widget_height,
            min = Pref.MINIMAL_WIDGET_AUTO, max = Pref.MINIMAL_WIDGET_MAX, step = HEIGHT_STEP,
            get = { it.more.modeMinimalWidgetHeight },
            set = { viewModel.set(Pref.modeMinimalWidgetHeight, it) },
            display = {
                if (it <= Pref.MINIMAL_WIDGET_AUTO) {
                    context.getString(R.string.minimal_color_auto)
                } else {
                    context.getString(R.string.padding_dp_value, it)
                }
            }
        )
    )

    private fun count(prefs: LauncherPrefs): Int = MinimalWidgets.parse(prefs.more.modeMinimalWidgets).size

    // Why no widget can be added now: the mode is off, so there is nowhere
    // to show it, or the stack is full.
    private fun cantAdd(prefs: LauncherPrefs): Int? = when {
        !prefs.more.modeMinimal -> R.string.minimal_widgets_off
        count(prefs) >= MinimalWidgets.MOST -> R.string.minimal_widgets_full
        else -> null
    }

    private fun styleName(style: MinimalClockStyle): Int = when (style) {
        MinimalClockStyle.LIGHT -> R.string.minimal_clock_light
        MinimalClockStyle.BOLD -> R.string.minimal_clock_bold
        MinimalClockStyle.STACKED -> R.string.minimal_clock_stacked
        MinimalClockStyle.SMALL -> R.string.minimal_clock_small
    }

    private fun colorName(context: Context, stored: String): CharSequence =
        if (stored.isEmpty()) {
            context.getString(R.string.minimal_color_auto)
        } else {
            SettingsCatalogue.colorLabel(context, stored, MinimalLook.LIGHT_TEXT)
        }

    private fun needs(
        switch: Int,
        on: (LauncherPrefs) -> Boolean
    ): (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
        SettingItem.HiddenBy(switch, SettingItem.HiddenBy.Needs.ON).takeIf { !on(prefs) }
    }

    private const val ICON_STEP = 2
    private const val HEIGHT_STEP = 20
}
