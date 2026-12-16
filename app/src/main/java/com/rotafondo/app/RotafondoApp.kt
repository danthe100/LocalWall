package com.rotafondo.app

import android.app.Application
import com.rotafondo.app.data.AlbumStore
import com.rotafondo.app.data.BackupManager
import com.rotafondo.app.data.Prefs
import com.rotafondo.app.wallpaper.RotationScheduler
import com.rotafondo.app.widget.RotafondoWidgetProvider

class RotafondoApp : Application() {

    lateinit var prefs: Prefs
        private set
    lateinit var albums: AlbumStore
        private set

    override fun onCreate() {
        super.onCreate()
        BackupManager.applyPendingRestore(this)
        prefs = Prefs(this)
        albums = AlbumStore(this)

        val settings = prefs.state.value
        val library = albums.library.value
        if (settings.activeAlbumId != null && library.album(settings.activeAlbumId) == null) {
            prefs.update { it.copy(activeAlbumId = library.albums.firstOrNull()?.id) }
        }
        if (settings.currentImageId != null && library.images.none { it.id == settings.currentImageId }) {
            prefs.update { it.copy(currentImageId = null, lastChangeAt = 0L) }
        }

        RotationScheduler.sync(this, prefs.state.value)

        if (prefs.state.value.currentImageId != null) {
            Thread {
                runCatching { RotafondoWidgetProvider.updateAll(this) }
            }.start()
        }
    }
}
