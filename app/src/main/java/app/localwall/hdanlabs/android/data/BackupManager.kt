package app.localwall.hdanlabs.android.data

import android.content.Context
import android.net.Uri
import app.localwall.hdanlabs.android.LocalWallApp
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupManager {

    private const val STAGING_DIR = "restore_pending"
    private const val BACKUP_META = "backup.json"
    private const val PREFIX_ALBUMS = "albums/"
    private const val PREFS_ENTRY = "shared_prefs/${Prefs.PREFS_NAME}.xml"
    private const val MAX_ENTRIES = 100_000

    data class BackupResult(val albums: Int, val images: Int, val cropped: Int)

    fun createBackup(context: Context, uri: Uri, prefs: Prefs): BackupResult {
        prefs.flush()
        val filesDir = context.filesDir
        val albumsDir = File(filesDir, AlbumStore.ALBUMS_DIR)
        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        val prefsFile = File(prefsDir, "${Prefs.PREFS_NAME}.xml")
        val lib = (context.applicationContext as LocalWallApp).albums.library.value

        var raw: OutputStream? = null
        var zip: ZipOutputStream? = null
        try {
            raw = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("No se pudo abrir el archivo de destino")
            zip = ZipOutputStream(BufferedOutputStream(raw))
            zip.setLevel(6)

            val meta = JSONObject()
                .put("app", "LocalWall")
                .put("schema", 1)
                .put("createdAt", System.currentTimeMillis())
            val metaBytes = meta.toString().toByteArray(Charsets.UTF_8)
            zip.putNextEntry(ZipEntry(BACKUP_META))
            zip.write(metaBytes)
            zip.closeEntry()

            if (albumsDir.isDirectory) {
                addTree(zip, albumsDir, "albums")
            }
            if (prefsFile.isFile) {
                zip.putNextEntry(ZipEntry("shared_prefs/${prefsFile.name}"))
                FileInputStream(prefsFile).use { input -> input.copyTo(zip, 64 * 1024) }
                zip.closeEntry()
            }
            zip.finish()
            zip.close()
            zip = null
            raw = null

            val croppedCount = File(albumsDir, "cropped").listFiles()
                ?.count { it.isFile && it.name.endsWith(".jpg") } ?: 0
            return BackupResult(
                albums = lib.albums.size,
                images = lib.images.size,
                cropped = croppedCount
            )
        } finally {
            closeQuietly(zip)
            closeQuietly(raw)
        }
    }

    fun stageRestore(context: Context, uri: Uri): Int {
        val filesDir = context.filesDir
        val staging = File(filesDir, STAGING_DIR)
        deleteRecursive(staging)
        if (!staging.mkdirs() && !staging.isDirectory) {
            throw IOException("No se pudo preparar la restauración")
        }
        var raw: InputStream? = null
        var zip: ZipInputStream? = null
        var entries = 0
        try {
            raw = context.contentResolver.openInputStream(uri)
                ?: throw IOException("No se pudo abrir la copia de seguridad")
            zip = ZipInputStream(BufferedInputStream(raw))
            val root = staging.canonicalPath
            val buffer = ByteArray(64 * 1024)
            var entry: ZipEntry?
            while (true) {
                entry = zip.nextEntry ?: break
                val originalName = entry.name ?: continue
                val name = originalName.replace('\\', '/')
                if (name.startsWith("/") || name.contains("..")) continue
                val allowed = name == BACKUP_META ||
                    name.startsWith(PREFIX_ALBUMS) ||
                    name == PREFS_ENTRY
                if (!allowed) continue
                if (entry.isDirectory) {
                    val dir = File(staging, name)
                    val canonical = dir.canonicalPath
                    if (canonical == root || canonical.startsWith(root + File.separator)) dir.mkdirs()
                    continue
                }
                val out = File(staging, name)
                val canonical = out.canonicalPath
                if (!canonical.startsWith(root + File.separator)) continue
                val parent = out.parentFile
                if (parent != null) parent.mkdirs()
                FileOutputStream(out).use { fos ->
                    var read: Int
                    while (true) {
                        read = zip.read(buffer)
                        if (read == -1) break
                        fos.write(buffer, 0, read)
                    }
                }
                entries++
                if (entries > MAX_ENTRIES) throw IOException("La copia contiene demasiados archivos")
            }
            zip.close()
            zip = null
            raw = null

            if (entries == 0) throw IOException("La copia está vacía")
            val restoredData = File(staging, "albums/data.json")
            if (!restoredData.isFile) throw IOException("La copia no es de LocalWall")
            return entries
        } catch (t: Throwable) {
            deleteRecursive(staging)
            closeQuietly(zip)
            closeQuietly(raw)
            if (t is IOException) throw t
            throw IOException("No se pudo leer la copia: ${t.message ?: "archivo dañado"}", t)
        } finally {
            closeQuietly(zip)
            closeQuietly(raw)
        }
    }

    /**
     * Applies a staged restore the next time the process starts, before the
     * store or the preferences are opened.
     */
    fun applyPendingRestore(context: Context): Boolean {
        return try {
            val filesDir = context.filesDir
            val staging = File(filesDir, STAGING_DIR)
            if (!staging.isDirectory) return false
            val stagedAlbums = File(staging, AlbumStore.ALBUMS_DIR)
            if (!stagedAlbums.isDirectory || !File(stagedAlbums, "data.json").isFile) {
                deleteRecursive(staging)
                return false
            }
            val targetAlbums = File(filesDir, AlbumStore.ALBUMS_DIR)
            deleteRecursive(targetAlbums)
            if (!copyTree(stagedAlbums, targetAlbums)) return false

            val stagedPrefs = File(staging, "shared_prefs")
            if (stagedPrefs.isDirectory) {
                val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
                val stagedPrefsFile = File(stagedPrefs, "${Prefs.PREFS_NAME}.xml")
                if (stagedPrefsFile.isFile) {
                    prefsDir.mkdirs()
                    copyFile(stagedPrefsFile, File(prefsDir, stagedPrefsFile.name))
                }
            }
            deleteRecursive(staging)
            true
        } catch (_: Throwable) {
            false
        }
    }

    /** Discards a staged restore when the user cancels it. */
    fun cancelPendingRestore(context: Context) {
        runCatching { deleteRecursive(File(context.filesDir, STAGING_DIR)) }
    }

    private fun addTree(zip: ZipOutputStream, base: File, prefix: String) {
        val children = base.listFiles() ?: return
        for (child in children) {
            val name = child.name
            if (name.endsWith(".tmp") || name.endsWith(".part")) continue
            val entryName = "$prefix/$name"
            if (child.isDirectory) {
                addTree(zip, child, entryName)
            } else if (child.isFile && child.canRead()) {
                zip.putNextEntry(ZipEntry(entryName))
                FileInputStream(child).use { input -> input.copyTo(zip, 64 * 1024) }
                zip.closeEntry()
            }
        }
    }

    private fun copyTree(source: File, destination: File): Boolean {
        if (!source.exists()) return true
        if (source.isDirectory) {
            if (!destination.isDirectory && !destination.mkdirs()) return false
            val children = source.listFiles() ?: return true
            for (child in children) {
                if (!copyTree(child, File(destination, child.name))) return false
            }
            return true
        }
        return copyFile(source, destination)
    }

    private fun copyFile(source: File, destination: File): Boolean {
        return try {
            val parent = destination.parentFile
            if (parent != null && !parent.isDirectory) parent.mkdirs()
            FileInputStream(source).use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output, 64 * 1024) }
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun deleteRecursive(file: File?) {
        if (file == null || !file.exists()) return
        val children = file.listFiles()
        if (children != null) {
            for (child in children) deleteRecursive(child)
        }
        file.delete()
    }

    private fun closeQuietly(c: java.io.Closeable?) {
        if (c != null) {
            try {
                c.close()
            } catch (_: Throwable) {
            }
        }
    }
}
