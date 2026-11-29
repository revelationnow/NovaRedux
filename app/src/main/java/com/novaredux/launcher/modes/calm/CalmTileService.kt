package com.novaredux.launcher.modes.calm

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.ContextThemeWrapper
import com.novaredux.launcher.R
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
            val prefs = applicationContext.appGraph.preferences.stored()
            val on = !CalmMode.on(prefs)
            if (!on && CalmOffWait.wanted(prefs)) {
                val themed = ContextThemeWrapper(this@CalmTileService, R.style.Theme_NovaRedux)
                showDialog(CalmOffWait.ask(themed) { turn(false) })
            } else {
                turn(on)
            }
        }
    }

    private fun turn(on: Boolean) {
        scope.launch {
            val preferences = applicationContext.appGraph.preferences
            preferences.setAll(CalmMode.turn(on, preferences.stored()))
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
