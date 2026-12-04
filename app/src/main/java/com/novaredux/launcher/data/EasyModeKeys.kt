package com.novaredux.launcher.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey

// Elderly mode was renamed Easy mode (#38) the day after it came, and its
// keys with it. What was set under an old key moves to the new one, unless
// the new one is set already, and the old keys go.
internal object EasyModeKeys : DataMigration<Preferences> {

    private val renamed = listOf("", "_dark", "_wallpaper", "_lock").map { part ->
        booleanPreferencesKey("mode_elderly$part") to booleanPreferencesKey("mode_easy$part")
    }

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        renamed.any { (old, _) -> old in currentData }

    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply {
            renamed.forEach { (old, new) ->
                val value = this[old]
                if (value != null && new !in this) this[new] = value
                remove(old)
            }
        }

    override suspend fun cleanUp() = Unit
}
