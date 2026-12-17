package app.localwall.hdanlabs.android.data

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

class AlbumStore(context: Context) {

    private val appContext = context.applicationContext
    private val rootDir = File(appContext.filesDir, ALBUMS_DIR)
    val imagesDir = File(rootDir, "images")
    val croppedDir = File(rootDir, "cropped")
    private val dataFile = File(rootDir, "data.json")
    private val lock = Any()

    private val _library = MutableStateFlow(load())
    val library: StateFlow<Library> = _library.asStateFlow()

    init {
        rootDir.mkdirs()
        imagesDir.mkdirs()
        croppedDir.mkdirs()
        if (!dataFile.exists()) {
            synchronized(lock) { persist(_library.value) }
        }
    }

    fun imageFile(image: WallpaperImage): File = File(imagesDir, image.fileName)

    fun croppedFile(imageId: String): File = File(croppedDir, "$imageId.jpg")

    fun coverFor(albumId: String): WallpaperImage? = _library.value.imagesOf(albumId).firstOrNull()

    private fun load(): Library {
        if (!dataFile.isFile) return Library()
        return try {
            val root = JSONObject(dataFile.readText())
            val albumsJson = root.optJSONArray("albums") ?: JSONArray()
            val albums = ArrayList<Album>(albumsJson.length())
            for (i in 0 until albumsJson.length()) {
                val o = albumsJson.optJSONObject(i) ?: continue
                val id = o.optString("id")
                if (id.isBlank()) continue
                albums.add(
                    Album(
                        id = id,
                        name = o.optString("name", "Álbum"),
                        createdAt = o.optLong("createdAt", 0L)
                    )
                )
            }
            val imagesJson = root.optJSONArray("images") ?: JSONArray()
            val images = ArrayList<WallpaperImage>(imagesJson.length())
            for (i in 0 until imagesJson.length()) {
                val o = imagesJson.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val albumId = o.optString("albumId")
                val fileName = o.optString("fileName")
                if (id.isBlank() || albumId.isBlank() || fileName.isBlank()) continue
                if (!File(imagesDir, fileName).isFile) continue
                images.add(
                    WallpaperImage(
                        id = id,
                        albumId = albumId,
                        fileName = fileName,
                        addedAt = o.optLong("addedAt", 0L),
                        width = o.optInt("width", 0),
                        height = o.optInt("height", 0)
                    )
                )
            }
            Library(albums.sortedBy { it.createdAt }, images)
        } catch (t: Throwable) {
            Library()
        }
    }

    private fun persist(lib: Library) {
        try {
            rootDir.mkdirs()
            val root = JSONObject()
            root.put("version", 1)
            val albumsJson = JSONArray()
            lib.albums.forEach { a ->
                albumsJson.put(
                    JSONObject()
                        .put("id", a.id)
                        .put("name", a.name)
                        .put("createdAt", a.createdAt)
                )
            }
            val imagesJson = JSONArray()
            lib.images.forEach { img ->
                imagesJson.put(
                    JSONObject()
                        .put("id", img.id)
                        .put("albumId", img.albumId)
                        .put("fileName", img.fileName)
                        .put("addedAt", img.addedAt)
                        .put("width", img.width)
                        .put("height", img.height)
                )
            }
            root.put("albums", albumsJson)
            root.put("images", imagesJson)
            val tmp = File(rootDir, "data.json.tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(dataFile)) {
                dataFile.delete()
                if (!tmp.renameTo(dataFile)) {
                    tmp.copyTo(dataFile, overwrite = true)
                    tmp.delete()
                }
            }
        } catch (_: Throwable) {
            // Keep running with in-memory data; the next save will retry.
        }
    }

    fun reload() {
        synchronized(lock) { _library.value = load() }
    }

    fun createAlbum(name: String): Album {
        val cleaned = name.trim().ifBlank { "Álbum" }
        val album = Album(
            id = UUID.randomUUID().toString(),
            name = cleaned,
            createdAt = System.currentTimeMillis()
        )
        synchronized(lock) {
            val current = _library.value
            val updated = current.copy(albums = current.albums + album)
            _library.value = updated
            persist(updated)
        }
        return album
    }

    fun renameAlbum(albumId: String, newName: String) {
        val cleaned = newName.trim().ifBlank { "Álbum" }
        synchronized(lock) {
            val current = _library.value
            val updated = current.copy(
                albums = current.albums.map { if (it.id == albumId) it.copy(name = cleaned) else it }
            )
            _library.value = updated
            persist(updated)
        }
    }

    fun deleteAlbum(albumId: String): List<WallpaperImage> {
        val removed: List<WallpaperImage>
        synchronized(lock) {
            val current = _library.value
            removed = current.images.filter { it.albumId == albumId }
            _library.value = current.copy(
                albums = current.albums.filterNot { it.id == albumId },
                images = current.images.filterNot { it.albumId == albumId }
            )
            persist(_library.value)
        }
        removed.forEach { img ->
            runCatching { File(imagesDir, img.fileName).delete() }
            runCatching { File(croppedDir, "${img.id}.jpg").delete() }
        }
        return removed
    }

    fun importImages(albumId: String, uris: List<Uri>): ImportSummary {
        if (uris.isEmpty()) return ImportSummary(0, 0)
        val resolver: ContentResolver = appContext.contentResolver
        val added = ArrayList<WallpaperImage>()
        var failed = 0
        val baseTime = System.currentTimeMillis()
        imagesDir.mkdirs()
        uris.forEachIndexed { index, uri ->
            val id = UUID.randomUUID().toString()
            val ext = extensionFor(resolver.getType(uri))
            val fileName = "$id.$ext"
            val target = File(imagesDir, fileName)
            val part = File(imagesDir, "$fileName.part")
            try {
                val input = resolver.openInputStream(uri) ?: throw IOException("Sin acceso a la imagen")
                input.use { src ->
                    FileOutputStream(part).use { dst -> src.copyTo(dst, 64 * 1024) }
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(part.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    part.delete()
                    failed++
                    return@forEachIndexed
                }
                if (!part.renameTo(target)) {
                    part.copyTo(target, overwrite = true)
                    part.delete()
                }
                added.add(
                    WallpaperImage(
                        id = id,
                        albumId = albumId,
                        fileName = fileName,
                        addedAt = baseTime + index,
                        width = bounds.outWidth,
                        height = bounds.outHeight
                    )
                )
            } catch (_: Throwable) {
                runCatching { part.delete() }
                runCatching { target.delete() }
                failed++
            }
        }
        if (added.isNotEmpty()) {
            synchronized(lock) {
                val current = _library.value
                if (current.album(albumId) == null) {
                    added.forEach { img ->
                        runCatching { File(imagesDir, img.fileName).delete() }
                    }
                } else {
                    val updated = current.copy(images = current.images + added)
                    _library.value = updated
                    persist(updated)
                }
            }
        }
        return ImportSummary(added.size, failed)
    }

    fun importRenderedImage(albumId: String, bitmap: Bitmap): WallpaperImage? {
        if (_library.value.album(albumId) == null) return null
        val id = UUID.randomUUID().toString()
        val fileName = "$id.jpg"
        val target = File(imagesDir, fileName)
        val part = File(imagesDir, "$fileName.part")
        imagesDir.mkdirs()
        try {
            FileOutputStream(part).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)) {
                    throw IOException("No se pudo guardar el recorte")
                }
            }
            if (part.length() <= 0L) throw IOException("No se pudo guardar el recorte")
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
        } catch (t: Throwable) {
            runCatching { part.delete() }
            runCatching { target.delete() }
            throw t
        }
        val image = WallpaperImage(
            id = id,
            albumId = albumId,
            fileName = fileName,
            addedAt = System.currentTimeMillis(),
            width = bitmap.width,
            height = bitmap.height
        )
        var saved = false
        synchronized(lock) {
            val current = _library.value
            if (current.album(albumId) != null) {
                val updated = current.copy(images = current.images + image)
                _library.value = updated
                persist(updated)
                saved = true
            }
        }
        if (!saved) {
            runCatching { target.delete() }
            return null
        }
        return image
    }

    fun deleteImage(imageId: String): WallpaperImage? {
        val removed: WallpaperImage?
        synchronized(lock) {
            val current = _library.value
            removed = current.images.firstOrNull { it.id == imageId }
            if (removed != null) {
                val updated = current.copy(images = current.images.filterNot { it.id == imageId })
                _library.value = updated
                persist(updated)
            }
        }
        if (removed != null) {
            runCatching { File(imagesDir, removed.fileName).delete() }
            runCatching { File(croppedDir, "${removed.id}.jpg").delete() }
        }
        return removed
    }

    private fun extensionFor(mime: String?): String = when (mime?.lowercase()) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        "image/heic", "image/heif" -> "heic"
        "image/bmp" -> "bmp"
        else -> "jpg"
    }

    companion object {
        const val ALBUMS_DIR = "albums"
    }
}
