package com.novaredux.launcher.modes.calm

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.novaredux.launcher.appGraph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

// Calm mode's Quick Settings tile (#29): on or off from the shade, as the
// switch on the Modes page turns it, a schedule's stretch included.
class CalmTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        scope.launch { show(CalmMode.on(applicationContext.appGraph.preferences.stored())) }
    }

    override fun onClick() {
        scope.launch {
            val preferences = applicationContext.appGraph.preferences
            val prefs = preferences.stored()
            val on = !CalmMode.on(prefs)
            preferences.setAll(CalmMode.turn(on, prefs))
            show(on)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun show(on: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
