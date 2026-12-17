package app.localwall.hdanlabs.android.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.media.ExifInterface
import android.os.Build
import android.view.WindowManager
import app.localwall.hdanlabs.android.LocalWallApp
import app.localwall.hdanlabs.android.data.Album
import app.localwall.hdanlabs.android.data.AppSettings
import app.localwall.hdanlabs.android.data.ApplyOutcome
import app.localwall.hdanlabs.android.data.ScaleMode
import app.localwall.hdanlabs.android.data.WallpaperImage
import app.localwall.hdanlabs.android.widget.LocalWallWidgetProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object WallpaperEngine {

    fun applyNext(context: Context): ApplyOutcome {
        val app = context.applicationContext as LocalWallApp
        val settings = app.prefs.state.value
        val lib = app.albums.library.value

        val active = lib.album(settings.activeAlbumId)
        val album: Album
        val images: List<WallpaperImage>
        if (active != null) {
            val albumImages = lib.imagesOf(active.id)
            if (albumImages.isEmpty()) {
                return ApplyOutcome(false, "El álbum «${active.name}» no tiene fotos")
            }
            album = active
            images = albumImages
        } else if (settings.activeAlbumId != null) {
            // The active album no longer exists: pick the first album with photos.
            val fallback = lib.albums.firstOrNull { lib.imagesOf(it.id).isNotEmpty() }
                ?: return ApplyOutcome(false, "Añade fotos a un álbum para empezar")
            album = fallback
            images = lib.imagesOf(fallback.id)
        } else {
            val fallback = lib.albums.firstOrNull { lib.imagesOf(it.id).isNotEmpty() }
                ?: return ApplyOutcome(false, "Añade fotos a un álbum para empezar")
            album = fallback
            images = lib.imagesOf(fallback.id)
        }

        val currentIndex = images.indexOfFirst { it.id == settings.currentImageId }
        val nextIndex = if (settings.shuffle) {
            if (images.size == 1) {
                0
            } else if (currentIndex < 0) {
                Random.nextInt(images.size)
            } else {
                val pick = Random.nextInt(images.size - 1)
                if (pick >= currentIndex) pick + 1 else pick
            }
        } else {
            if (currentIndex < 0) 0 else (currentIndex + 1) % images.size
        }
        return applyImageInternal(context, images[nextIndex], album)
    }

    fun applySpecific(context: Context, imageId: String): ApplyOutcome {
        val app = context.applicationContext as LocalWallApp
        val lib = app.albums.library.value
        val image = lib.images.firstOrNull { it.id == imageId }
            ?: return ApplyOutcome(false, "La imagen ya no existe")
        val album = lib.album(image.albumId)
        return applyImageInternal(context, image, album)
    }

    private fun applyImageInternal(
        context: Context,
        image: WallpaperImage,
        album: Album?
    ): ApplyOutcome {
        val app = context.applicationContext as LocalWallApp
        val settings = app.prefs.state.value
        val source = File(app.albums.imagesDir, image.fileName)
        if (!source.isFile) return ApplyOutcome(false, "No se encontró la imagen")
        val rendered = try {
            renderWallpaper(context, source, settings)
        } catch (_: Throwable) {
            return ApplyOutcome(false, "No se pudo procesar la imagen")
        }
        try {
            applyBitmap(context, rendered, settings)
            saveCropped(context, rendered, image.id)
        } catch (_: Throwable) {
            rendered.recycle()
            return ApplyOutcome(false, "No se pudo aplicar el fondo")
        }
        rendered.recycle()

        app.prefs.update {
            it.copy(
                activeAlbumId = image.albumId,
                currentImageId = image.id,
                lastChangeAt = System.currentTimeMillis()
            )
        }
        runCatching { LocalWallWidgetProvider.updateAll(context) }
        return ApplyOutcome(true, "Fondo actualizado", image, album)
    }

    private fun renderWallpaper(
        context: Context,
        sourceFile: File,
        settings: AppSettings
    ): Bitmap {
        val (w, h) = screenSize(context)
        val src = decodeSource(sourceFile, w, h)
        var result: Bitmap? = null
        try {
            result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

            if (settings.scaleMode == ScaleMode.FIT_BLUR) {
                val bg = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                drawCenterCrop(Canvas(bg), src, paint)
                val bgRadius = max(28, min(w, h) / 20)
                val bgBlurred = blurBitmap(bg, bgRadius)
                if (bgBlurred !== bg) bg.recycle() else bg.recycle()
                canvas.drawBitmap(bgBlurred, 0f, 0f, null)
                bgBlurred.recycle()

                val scale = min(w / src.width.toFloat(), h / src.height.toFloat())
                val dw = src.width * scale
                val dh = src.height * scale
                val left = (w - dw) / 2f
                val top = (h - dh) / 2f
                canvas.drawBitmap(src, null, RectF(left, top, left + dw, top + dh), paint)
            } else {
                drawCenterCrop(canvas, src, paint)
            }

            val density = context.resources.displayMetrics.density
            if (settings.blur > 0.05f) {
                val radius = (settings.blur * 18f * density).toInt().coerceAtLeast(1)
                val blurred = blurBitmap(result, radius)
                if (blurred !== result) {
                    result.recycle()
                    result = blurred
                }
            }

            val overlay = Canvas(result)
            val dimAlpha = (settings.dim.coerceIn(0f, 0.85f) * 255f).toInt()
            if (dimAlpha > 0) {
                overlay.drawColor(Color.argb(dimAlpha, 0, 0, 0))
            }
            if (settings.vignette > 0.01f) {
                val alpha = (settings.vignette.coerceIn(0f, 0.9f) * 255f).toInt()
                val shader = RadialGradient(
                    w / 2f,
                    h / 2f,
                    max(w, h) * 0.78f,
                    intArrayOf(
                        Color.argb(0, 0, 0, 0),
                        Color.argb((alpha * 0.35f).toInt(), 0, 0, 0),
                        Color.argb(alpha, 0, 0, 0)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                val vp = Paint(Paint.ANTI_ALIAS_FLAG)
                vp.shader = shader
                overlay.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vp)
            }
            return result
        } catch (t: Throwable) {
            result?.recycle()
            throw t
        } finally {
            src.recycle()
        }
    }

    private fun applyBitmap(context: Context, bitmap: Bitmap, settings: AppSettings) {
        val wm = WallpaperManager.getInstance(context)
        val lockFlag = if (settings.lockScreen) WallpaperManager.FLAG_LOCK else 0
        val flags = WallpaperManager.FLAG_SYSTEM or lockFlag
        try {
            wm.setBitmap(bitmap, null, true, flags)
        } catch (first: Throwable) {
            if (lockFlag != 0) {
                try {
                    wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                } catch (second: Throwable) {
                    throw IOException("No se pudo aplicar el fondo", second)
                }
            } else {
                throw IOException("No se pudo aplicar el fondo", first)
            }
        }
    }

    private fun saveCropped(context: Context, bitmap: Bitmap, imageId: String) {
        val dir = File(context.filesDir, "albums/cropped")
        dir.mkdirs()
        val out = File(dir, "$imageId.jpg")
        FileOutputStream(out).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
        }
    }

    fun screenSize(context: Context): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = context.getSystemService(WindowManager::class.java)
            val bounds = wm?.maximumWindowMetrics?.bounds
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                return bounds.width() to bounds.height()
            }
        }
        val dm = context.resources.displayMetrics
        val w = if (dm.widthPixels > 0) dm.widthPixels else 1080
        val h = if (dm.heightPixels > 0) dm.heightPixels else 2400
        return w to h
    }

    private fun decodeSource(file: File, targetW: Int, targetH: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Imagen no válida")
        }
        var sample = 1
        val maxTarget = max(targetW, targetH)
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxTarget * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, opts)
            ?: throw IOException("No se pudo leer la imagen")
        return applyExifOrientation(file, decoded)
    }

    private fun applyExifOrientation(file: File, bitmap: Bitmap): Bitmap {
        val orientation = try {
            val exif = ExifInterface(file.absolutePath)
            exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
            else -> return bitmap
        }
        return try {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        } catch (_: Throwable) {
            bitmap
        }
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, paint: Paint) {
        val cw = canvas.width.toFloat()
        val ch = canvas.height.toFloat()
        val scale = max(cw / src.width, ch / src.height)
        val dw = src.width * scale
        val dh = src.height * scale
        val left = (cw - dw) / 2f
        val top = (ch - dh) / 2f
        canvas.drawBitmap(src, null, RectF(left, top, left + dw, top + dh), paint)
    }

    private fun blurBitmap(src: Bitmap, radius: Int): Bitmap {
        if (radius <= 0) return src
        val w = src.width
        val h = src.height
        val r = (radius / 2).coerceAtLeast(1).coerceAtMost(min(w, h) / 4)
        if (r <= 0) return src
        var cur = IntArray(w * h)
        src.getPixels(cur, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        repeat(2) {
            blurHorizontal(cur, tmp, w, h, r)
            blurVertical(tmp, cur, w, h, r)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(cur, 0, w, 0, 0, w, h)
        return out
    }

    private fun blurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = 2 * r + 1
        for (y in 0 until h) {
            val row = y * w
            var sa = 0
            var sr = 0
            var sg = 0
            var sb = 0
            for (i in -r..r) {
                val p = src[row + i.coerceIn(0, w - 1)]
                sa += (p ushr 24) and 0xFF
                sr += (p ushr 16) and 0xFF
                sg += (p ushr 8) and 0xFF
                sb += p and 0xFF
            }
            for (x in 0 until w) {
                dst[row + x] = ((sa / div) shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                val outP = src[row + (x - r).coerceIn(0, w - 1)]
                val inP = src[row + (x + r + 1).coerceIn(0, w - 1)]
                sa += ((inP ushr 24) and 0xFF) - ((outP ushr 24) and 0xFF)
                sr += ((inP ushr 16) and 0xFF) - ((outP ushr 16) and 0xFF)
                sg += ((inP ushr 8) and 0xFF) - ((outP ushr 8) and 0xFF)
                sb += (inP and 0xFF) - (outP and 0xFF)
            }
        }
    }

    private fun blurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
        val div = 2 * r + 1
        for (x in 0 until w) {
            var sa = 0
            var sr = 0
            var sg = 0
            var sb = 0
            for (i in -r..r) {
                val p = src[i.coerceIn(0, h - 1) * w + x]
                sa += (p ushr 24) and 0xFF
                sr += (p ushr 16) and 0xFF
                sg += (p ushr 8) and 0xFF
                sb += p and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] = ((sa / div) shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                val outP = src[(y - r).coerceIn(0, h - 1) * w + x]
                val inP = src[(y + r + 1).coerceIn(0, h - 1) * w + x]
                sa += ((inP ushr 24) and 0xFF) - ((outP ushr 24) and 0xFF)
                sr += ((inP ushr 16) and 0xFF) - ((outP ushr 16) and 0xFF)
                sg += ((inP ushr 8) and 0xFF) - ((outP ushr 8) and 0xFF)
                sb += (inP and 0xFF) - (outP and 0xFF)
            }
        }
    }
}
