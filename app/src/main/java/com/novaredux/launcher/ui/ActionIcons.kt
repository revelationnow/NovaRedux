package com.novaredux.launcher.ui

import androidx.annotation.DrawableRes
import com.novaredux.launcher.R
import com.novaredux.launcher.gesture.GestureAction

// Drawable tile for each launcher action placed on the home screen. The whens
// are exhaustive so a new GestureAction fails compilation here until it gets a
// tile, mirroring EnumLabels.
object ActionIcons {

    @DrawableRes
    fun of(action: GestureAction): Int = when (action) {
        GestureAction.OPEN_DRAWER -> R.drawable.ic_action_drawer
        GestureAction.OPEN_SEARCH -> R.drawable.ic_action_search
        GestureAction.EXPAND_NOTIFICATIONS -> R.drawable.ic_action_notifications
        GestureAction.QUICK_SETTINGS -> R.drawable.ic_action_quick_settings
        GestureAction.RECENTS -> R.drawable.ic_action_recents
        GestureAction.SCREENSHOT -> R.drawable.ic_action_screenshot
        GestureAction.POWER_MENU -> R.drawable.ic_action_power
        GestureAction.SPLIT_SCREEN -> R.drawable.ic_action_split_screen
        GestureAction.TORCH -> R.drawable.ic_action_torch
        GestureAction.SHOW_WIDGET -> R.drawable.ic_action_widget
        GestureAction.LOCK_SCREEN -> R.drawable.ic_action_lock
        GestureAction.OPEN_SETTINGS -> R.drawable.ic_action_settings
        GestureAction.DEFAULT_PAGE -> R.drawable.ic_action_home
        GestureAction.TOGGLE_DOCK -> R.drawable.ic_action_dock
        GestureAction.TOGGLE_STATUS_BAR -> R.drawable.ic_action_status_bar
        GestureAction.DESKTOP_PREVIEWS -> R.drawable.ic_action_previews
        GestureAction.OPEN_FEED -> R.drawable.ic_action_feed
        GestureAction.ASSISTANT -> R.drawable.ic_action_assistant
        GestureAction.VOICE_SEARCH -> R.drawable.ic_action_voice
        GestureAction.PRIVATE_SPACE -> R.drawable.ic_action_private_space
        GestureAction.TOGGLE_EINK -> R.drawable.ic_action_eink
        GestureAction.REFRESH_SCREEN -> R.drawable.ic_action_refresh_screen
        GestureAction.TOGGLE_CALM -> R.drawable.ic_action_calm
        GestureAction.SEARCH_QUERY -> R.drawable.ic_action_search
        // Not offered as standalone home icons (they need a specific gesture
        // context or a payload target), but map to something sensible.
        GestureAction.LAUNCH_APP,
        GestureAction.LAUNCH_SHORTCUT,
        GestureAction.LAUNCH_INTENT -> R.drawable.ic_action_drawer
        GestureAction.JUMP_TO_PAGE -> R.drawable.ic_action_home
        GestureAction.NONE -> R.drawable.ic_action_drawer
    }
}
