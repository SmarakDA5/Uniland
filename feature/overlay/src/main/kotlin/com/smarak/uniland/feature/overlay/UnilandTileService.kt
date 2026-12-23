package com.smarak.uniland.feature.overlay

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Quick Settings Tile to toggle Origin Island overlay on/off from the shade.
 */
class UnilandTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        if (UnilandOverlayService.isRunning) {
            UnilandOverlayService.stop(this)
        } else {
            UnilandOverlayService.start(this)
        }
        refreshTile()
    }

    private fun refreshTile() {
        qsTile?.let { tile ->
            tile.state = if (UnilandOverlayService.isRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.label = "Uniland"
            tile.updateTile()
        }
    }
}
