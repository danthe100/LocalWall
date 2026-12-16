package com.rotafondo.app

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.rotafondo.app.wallpaper.WallpaperEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class QuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        val app = application as RotafondoApp
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { WallpaperEngine.applyNext(app) }
            Handler(Looper.getMainLooper()).post { updateTile() }
        }
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val app = application as RotafondoApp
        tile.state = if (app.prefs.state.value.rotationEnabled) {
            Tile.STATE_ACTIVE
        } else {
            Tile.STATE_INACTIVE
        }
        tile.label = getString(R.string.tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.contentDescription = getString(R.string.shortcut_next_long)
        }
        tile.updateTile()
    }
}
