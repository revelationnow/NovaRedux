package com.novaredux.launcher.data

import com.novaredux.launcher.modes.minimal.MinimalWidgets

// Every host id something still points at: widgets on the pages with their
// stacks (#10) and swipes (#14), widget cards, the search bar's stand-in and
// Minimal mode's stack (#40). The orphan sweep deletes whatever this leaves
// out each time home is made, so a new place for widgets must be added here.
object ReferencedWidgets {

    fun ids(model: LauncherModel, prefs: LauncherPrefs): Set<Int> =
        (model.items.flatMap(WidgetStacks::ids) +
            model.items.flatMap(ShutterWidgets::ids) +
            model.feedCards.mapNotNull { it.appWidgetId } +
            listOfNotNull(prefs.searchBarWidgetId.takeIf { it != 0 }) +
            MinimalWidgets.parse(prefs.more.modeMinimalWidgets).map { it.id }).toSet()
}
