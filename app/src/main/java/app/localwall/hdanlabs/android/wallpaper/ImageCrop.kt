package app.localwall.hdanlabs.android.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max

/**
 * Screen-sized crop pipeline used by the "Recortar" editor.
 *
 * [CropSpec] stores the normalized center of the crop window inside the
 * oriented source image and a zoom factor relative to cover scale. That makes
 * the interactive preview independent of the source resolution and lets the
 * final bitmap be rendered at exact screen dimensions.
 */
object ImageCrop {

    data class CropSpec(
        val outputWidth: Int,
        val outputHeight: Int,
        val centerX: Float = 0.5f,
        val centerY: Float = 0.5f,
        val zoom: Float = 1f
    )

    fun copyToCache(context: Context, uri: Uri): File {
        val dir = File(context.cacheDir, "crop").apply { mkdirs() }
        val file = File.createTempFile("source_", ".img", dir)
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("No se pudo abrir la imagen")
            input.use { src ->
                FileOutputStream(file).use { dst -> src.copyTo(dst, 64 * 1024) }
            }
            if (file.length() <= 0L) throw IOException("La imagen está vacía")
            return file
        } catch (t: Throwable) {
            runCatching { file.delete() }
            throw t
        }
    }

    fun decodeOriented(file: File, maxDimension: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("Imagen no válida")
        }
        var sample = 1
        val limit = maxDimension.coerceAtLeast(1)
        while (max(bounds.outWidth, bounds.outHeight) / sample > limit) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, opts)
            ?: throw IOException("No se pudo leer la imagen")
        return applyExifOrientation(file, decoded)
    }

    fun render(source: File, spec: CropSpec): Bitmap {
        val outW = spec.outputWidth.coerceAtLeast(1)
        val outH = spec.outputHeight.coerceAtLeast(1)
        // Decode with extra resolution so zooming in still yields a crisp crop.
        val src = decodeOriented(source, max(outW, outH) * 3)
        try {
            val srcW = src.width.toFloat()
            val srcH = src.height.toFloat()
            val baseScale = max(outW / srcW, outH / srcH)
            val zoom = spec.zoom.coerceIn(1f, 6f)
            val scale = baseScale * zoom
            val cropW = (outW / scale).coerceAtMost(srcW)
            val cropH = (outH / scale).coerceAtMost(srcH)
            val left = (spec.centerX * srcW - cropW / 2f)
                .coerceIn(0f, max(0f, srcW - cropW))
            val top = (spec.centerY * srcH - cropH / 2f)
                .coerceIn(0f, max(0f, srcH - cropH))
            val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.save()
            canvas.translate(-left * scale, -top * scale)
            canvas.scale(scale, scale)
            canvas.drawBitmap(src, 0f, 0f, paint)
            canvas.restore()
            return out
        } finally {
            src.recycle()
        }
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
}
