package com.novaredux.launcher.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Elderly mode is Easy mode now (#38): what was set under its old keys
// carries over.
class EasyModeKeysTest {

    private val oldOn = booleanPreferencesKey("mode_elderly")
    private val oldLock = booleanPreferencesKey("mode_elderly_lock")

    @Test
    fun whatWasSetAsElderlyModeCarriesOver() = runBlocking {
        val old = mutablePreferencesOf(oldOn to true, oldLock to false)
        assertTrue(EasyModeKeys.shouldMigrate(old))
        val moved = EasyModeKeys.migrate(old)
        assertNull(moved[oldOn])
        assertNull(moved[oldLock])
        assertFalse(EasyModeKeys.shouldMigrate(moved))
        val prefs = LauncherPreferences.decode(moved)
        assertTrue(prefs.more.modeEasy)
        assertFalse(prefs.more.modeEasyLock)
    }

    @Test
    fun aNewKeyAlreadySetStays() = runBlocking {
        val both = mutablePreferencesOf(oldOn to true, Pref.modeEasy.key to false)
        assertEquals(false, LauncherPreferences.decode(EasyModeKeys.migrate(both)).more.modeEasy)
        assertFalse(EasyModeKeys.shouldMigrate(emptyPreferences()))
    }
}
