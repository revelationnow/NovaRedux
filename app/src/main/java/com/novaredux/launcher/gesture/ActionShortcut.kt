package com.novaredux.launcher.gesture

import android.os.Build

// A launcher action placed on the home screen as a tappable icon (a
// launcher-action shortcut). Encoded into LauncherItem.intentUri so launchItem can route
// it back through runAction - which respects live state like the feed toggle
// or the accessibility requirement - instead of firing a raw intent.
//
// Encoding: "novaredux://action/<ACTION>[?p=<payload>]". The payload backs
// JUMP_TO_PAGE (page index) and the launch-app/shortcut targets, matching the
// gesture payload conventions.
object ActionShortcut {

    const val PREFIX = "novaredux://action/"

    // Its name before 28 Nov 2026 (docs/NAMES.md), and Supernova's: still
    // read, from older layouts and from Supernova backups.
    const val SUPERNOVA_PREFIX = "supernova://action/"

    fun encode(action: GestureAction, payload: String? = null): String =
        PREFIX + action.name + (payload?.takeIf { it.isNotEmpty() }?.let { "?p=$it" }.orEmpty())

    // Null when the uri is not one of ours, so callers can fall through to the
    // arbitrary-intent path.
    fun decode(intentUri: String?): GestureBinding? {
        val prefix = listOf(PREFIX, SUPERNOVA_PREFIX).firstOrNull { intentUri?.startsWith(it) == true }
        if (intentUri == null || prefix == null) return null
        val rest = intentUri.removePrefix(prefix)
        val name = rest.substringBefore("?p=")
        val payload = if (rest.contains("?p=")) rest.substringAfter("?p=").ifEmpty { null } else null
        val action = GestureAction.fromName(name)
        if (action.needsPayload && payload == null) return null
        return GestureBinding(action, payload)
    }

    // Actions that make sense as a standalone home icon: no NONE, and nothing
    // that only means something bound to a specific gesture direction. Payload
    // actions (launch app/shortcut, jump to page) are offered as their own
    // pickable targets by the UI, not from this list.
    val choices: List<GestureAction> = listOf(
        GestureAction.OPEN_DRAWER,
        GestureAction.OPEN_SEARCH,
        GestureAction.EXPAND_NOTIFICATIONS,
        GestureAction.QUICK_SETTINGS,
        GestureAction.RECENTS,
        GestureAction.LOCK_SCREEN,
        GestureAction.SCREENSHOT,
        GestureAction.POWER_MENU,
        GestureAction.SPLIT_SCREEN,
        GestureAction.TORCH,
        GestureAction.OPEN_SETTINGS,
        GestureAction.DEFAULT_PAGE,
        GestureAction.TOGGLE_DOCK,
        GestureAction.TOGGLE_STATUS_BAR,
        GestureAction.DESKTOP_PREVIEWS,
        GestureAction.OPEN_FEED,
        GestureAction.ASSISTANT,
        GestureAction.VOICE_SEARCH,
        GestureAction.PRIVATE_SPACE,
        GestureAction.TOGGLE_EINK,
        GestureAction.REFRESH_SCREEN,
        GestureAction.TOGGLE_CALM
    )

    // What a picker lists on this phone: the private space action only
    // where there is a private space to open, and Split screen only below
    // Android 12L, which stopped doing it for accessibility services (#5).
    fun offered(
        actions: List<GestureAction>,
        hasPrivateSpace: Boolean,
        splitScreen: Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S_V2
    ): List<GestureAction> = actions.filter {
        (hasPrivateSpace || it != GestureAction.PRIVATE_SPACE) && (splitScreen || it != GestureAction.SPLIT_SCREEN)
    }
}
