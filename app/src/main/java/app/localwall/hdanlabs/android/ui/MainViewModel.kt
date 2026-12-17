package app.localwall.hdanlabs.android.ui

import android.graphics.Bitmap
import android.net.Uri
import android.os.Process
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.localwall.hdanlabs.android.LocalWallApp
import app.localwall.hdanlabs.android.data.BackupManager
import app.localwall.hdanlabs.android.data.CornerStyle
import app.localwall.hdanlabs.android.data.ScaleMode
import app.localwall.hdanlabs.android.data.ThemeMode
import app.localwall.hdanlabs.android.wallpaper.ImageCrop
import app.localwall.hdanlabs.android.wallpaper.RotationScheduler
import app.localwall.hdanlabs.android.wallpaper.WallpaperEngine
import app.localwall.hdanlabs.android.widget.LocalWallWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.system.exitProcess

class MainViewModel(private val app: LocalWallApp) : ViewModel() {

    val library = app.albums.library
    val settings = app.prefs.state

    private val _busy = MutableStateFlow<String?>(null)
    val busy: StateFlow<String?> = _busy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _restoreReady = MutableStateFlow(false)
    val restoreReady: StateFlow<Boolean> = _restoreReady.asStateFlow()

    fun imagePath(fileName: String): String = File(app.albums.imagesDir, fileName).absolutePath

    fun croppedPath(imageId: String): String = app.albums.croppedFile(imageId).absolutePath

    fun coverPath(albumId: String): String? {
        val cover = app.albums.coverFor(albumId) ?: return null
        return imagePath(cover.fileName)
    }

    private fun notify(message: String) {
        _messages.tryEmit(message)
    }

    private fun launchBusy(label: String, block: () -> Unit) {
        viewModelScope.launch {
            _busy.value = label
            try {
                withContext(Dispatchers.IO) { block() }
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                notify(t.message ?: "No se pudo completar la operación")
            } finally {
                _busy.value = null
            }
        }
    }

    // ----- Albums -----

    fun createAlbum(name: String) {
        val album = app.albums.createAlbum(name)
        notify("Álbum «${album.name}» creado")
    }

    fun renameAlbum(albumId: String, name: String) {
        app.albums.renameAlbum(albumId, name)
        notify("Nombre actualizado")
    }

    fun deleteAlbum(albumId: String) {
        val album = library.value.album(albumId) ?: return
        launchBusy("Eliminando «${album.name}»…") {
            val removed = app.albums.deleteAlbum(albumId)
            val removedIds = removed.map { it.id }.toSet()
            val lib = app.albums.library.value
            app.prefs.update { s ->
                var updated = s
                if (s.activeAlbumId == albumId) {
                    val fallback = lib.albums.firstOrNull { lib.imagesOf(it.id).isNotEmpty() }?.id
                        ?: lib.albums.firstOrNull()?.id
                    updated = updated.copy(activeAlbumId = fallback)
                }
                if (s.currentImageId != null && removedIds.contains(s.currentImageId)) {
                    updated = updated.copy(currentImageId = null, lastChangeAt = 0L)
                }
                updated
            }
            if (removed.isNotEmpty()) {
                runCatching { LocalWallWidgetProvider.updateAll(app) }
            }
            notify("Álbum «${album.name}» eliminado")
        }
    }

    fun setActiveAlbum(albumId: String) {
        val album = library.value.album(albumId) ?: return
        if (library.value.imagesOf(albumId).isEmpty()) {
            notify("El álbum «${album.name}» no tiene fotos")
            return
        }
        launchBusy("Aplicando fondo…") {
            app.prefs.update { it.copy(activeAlbumId = albumId) }
            val outcome = WallpaperEngine.applyNext(app)
            notify(
                if (outcome.success) {
                    outcome.album?.let { "Fondo aplicado: ${it.name}" } ?: outcome.message
                } else {
                    outcome.message
                }
            )
        }
    }

    fun importImages(albumId: String, uris: List<Uri>) {
        if (uris.isEmpty()) return
        launchBusy(if (uris.size == 1) "Importando imagen…" else "Importando ${uris.size} imágenes…") {
            val summary = app.albums.importImages(albumId, uris)
            if (summary.added > 0) {
                val s = app.prefs.state.value
                if (s.activeAlbumId == null || app.albums.library.value.album(s.activeAlbumId) == null) {
                    app.prefs.update { it.copy(activeAlbumId = albumId) }
                }
            }
            val text = when {
                summary.added == 0 && summary.failed == 0 -> "No se seleccionaron imágenes"
                summary.added == 0 -> "No se pudo importar ninguna imagen"
                summary.failed == 0 ->
                    if (summary.added == 1) "Se añadió 1 imagen"
                    else "Se añadieron ${summary.added} imágenes"
                else -> "Se añadieron ${summary.added} imágenes · ${summary.failed} con error"
            }
            notify(text)
        }
    }

    fun screenSize(): Pair<Int, Int> = WallpaperEngine.screenSize(app)

    fun importCroppedImage(
        albumId: String,
        uri: Uri,
        centerX: Float,
        centerY: Float,
        zoom: Float
    ) {
        launchBusy("Recortando imagen…") {
            val (w, h) = WallpaperEngine.screenSize(app)
            val spec = ImageCrop.CropSpec(
                outputWidth = w,
                outputHeight = h,
                centerX = centerX,
                centerY = centerY,
                zoom = zoom
            )
            var temp: File? = null
            var rendered: Bitmap? = null
            try {
                temp = ImageCrop.copyToCache(app, uri)
                rendered = ImageCrop.render(temp, spec)
                val saved = app.albums.importRenderedImage(albumId, rendered)
                    ?: throw java.io.IOException("El álbum ya no existe")
                val s = app.prefs.state.value
                if (s.activeAlbumId == null || app.albums.library.value.album(s.activeAlbumId) == null) {
                    app.prefs.update { it.copy(activeAlbumId = albumId) }
                }
                notify("Recorte añadido al álbum (${saved.width}×${saved.height})")
            } finally {
                rendered?.recycle()
                runCatching { temp?.delete() }
            }
        }
    }

    fun deleteImage(imageId: String) {
        launchBusy("Eliminando imagen…") {
            val removed = app.albums.deleteImage(imageId) ?: return@launchBusy
            val s = app.prefs.state.value
            if (s.currentImageId == removed.id) {
                app.prefs.update { it.copy(currentImageId = null, lastChangeAt = 0L) }
                runCatching { LocalWallWidgetProvider.updateAll(app) }
            }
            notify("Imagen eliminada")
        }
    }

    // ----- Wallpaper -----

    fun applyNext() {
        launchBusy("Aplicando fondo…") {
            val outcome = WallpaperEngine.applyNext(app)
            notify(
                if (outcome.success) {
                    outcome.album?.let { "Fondo aplicado: ${it.name}" } ?: outcome.message
                } else {
                    outcome.message
                }
            )
        }
    }

    fun applyImage(imageId: String) {
        launchBusy("Aplicando fondo…") {
            val outcome = WallpaperEngine.applySpecific(app, imageId)
            notify(
                if (outcome.success) {
                    outcome.album?.let { "Fondo aplicado: ${it.name}" } ?: outcome.message
                } else {
                    outcome.message
                }
            )
        }
    }

    // ----- Rotation -----

    fun setRotationEnabled(enabled: Boolean) {
        val updated = app.prefs.update { it.copy(rotationEnabled = enabled) }
        RotationScheduler.sync(app, updated)
        notify(if (enabled) "Rotación automática activada" else "Rotación automática en pausa")
    }

    fun setInterval(minutes: Int) {
        val updated = app.prefs.update { it.copy(intervalMinutes = minutes) }
        RotationScheduler.sync(app, updated)
    }

    fun setShuffle(enabled: Boolean) {
        app.prefs.update { it.copy(shuffle = enabled) }
    }

    fun setLockScreen(enabled: Boolean) {
        app.prefs.update { it.copy(lockScreen = enabled) }
    }

    // ----- Appearance -----

    fun setThemeMode(mode: ThemeMode) {
        app.prefs.update { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        app.prefs.update { it.copy(dynamicColor = enabled) }
    }

    fun setAccentHue(hue: Float) {
        app.prefs.update {
            it.copy(accentHue = hue.coerceIn(0f, 360f), dynamicColor = false)
        }
    }

    fun setAmoled(enabled: Boolean) {
        app.prefs.update { it.copy(amoled = enabled) }
    }

    fun setCornerStyle(style: CornerStyle) {
        app.prefs.update { it.copy(cornerStyle = style) }
    }

    fun setGridColumns(columns: Int) {
        app.prefs.update { it.copy(albumGridColumns = columns.coerceIn(2, 3)) }
    }

    fun resetAppearance() {
        app.prefs.resetAppearance()
        notify("Apariencia restablecida")
    }

    // ----- Effects -----

    fun setScaleMode(mode: ScaleMode) {
        app.prefs.update { it.copy(scaleMode = mode) }
    }

    fun setDim(value: Float) {
        app.prefs.update { it.copy(dim = value.coerceIn(0f, 1f)) }
    }

    fun setBlur(value: Float) {
        app.prefs.update { it.copy(blur = value.coerceIn(0f, 1f)) }
    }

    fun setVignette(value: Float) {
        app.prefs.update { it.copy(vignette = value.coerceIn(0f, 1f)) }
    }

    // ----- Backup -----

    fun createBackup(uri: Uri) {
        launchBusy("Creando copia de seguridad…") {
            try {
                val result = BackupManager.createBackup(app, uri, app.prefs)
                app.prefs.update { it.copy(lastBackupAt = System.currentTimeMillis()) }
                val photos = if (result.images == 1) "1 imagen" else "${result.images} imágenes"
                val albums = if (result.albums == 1) "1 álbum" else "${result.albums} álbumes"
                notify("Copia guardada: $albums, $photos")
            } catch (t: Throwable) {
                notify("No se pudo crear la copia: ${t.message ?: "error desconocido"}")
            }
        }
    }

    fun stageRestore(uri: Uri) {
        launchBusy("Leyendo copia de seguridad…") {
            try {
                BackupManager.stageRestore(app, uri)
                _restoreReady.value = true
            } catch (t: Throwable) {
                notify(t.message ?: "No se pudo leer la copia")
            }
        }
    }

    fun cancelRestore() {
        BackupManager.cancelPendingRestore(app)
        _restoreReady.value = false
    }

    fun confirmRestoreAndExit() {
        // The staged restore is applied by LocalWallApp.onCreate on the next launch.
        Process.killProcess(Process.myPid())
        exitProcess(0)
    }

    companion object {
        fun factory(app: LocalWallApp): ViewModelProvider.Factory = viewModelFactory {
            initializer { MainViewModel(app) }
        }
    }
}
