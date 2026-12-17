package app.localwall.hdanlabs.android.ui.screens

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.localwall.hdanlabs.android.wallpaper.ImageCrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Full-screen editor that lets the user pick which part of a photo becomes a
 * new album image sized exactly to the device screen.
 */
@Composable
fun CropEditorDialog(
    sourceUri: Uri,
    screenWidth: Int,
    screenHeight: Int,
    onDismiss: () -> Unit,
    onConfirm: (centerX: Float, centerY: Float, zoom: Float) -> Unit
) {
    val context = LocalContext.current
    var preview by remember(sourceUri) { mutableStateOf<ImageBitmap?>(null) }
    var error by remember(sourceUri) { mutableStateOf<String?>(null) }
    val cachedFile = remember(sourceUri) { mutableStateOf<File?>(null) }
    var zoom by remember(sourceUri) { mutableStateOf(1f) }
    var centerX by remember(sourceUri) { mutableStateOf(0.5f) }
    var centerY by remember(sourceUri) { mutableStateOf(0.5f) }
    var frameSize by remember(sourceUri) { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(sourceUri) {
        preview = null
        error = null
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val file = ImageCrop.copyToCache(context, sourceUri)
                try {
                    val bitmap = ImageCrop.decodeOriented(file, 2048)
                    file to bitmap
                } catch (t: Throwable) {
                    runCatching { file.delete() }
                    throw t
                }
            }
        }
        result.onSuccess { (file, bitmap) ->
            cachedFile.value = file
            zoom = 1f
            centerX = 0.5f
            centerY = 0.5f
            preview = bitmap.asImageBitmap()
        }.onFailure { t ->
            error = t.message ?: "No se pudo abrir la imagen"
        }
    }

    DisposableEffect(sourceUri) {
        onDispose {
            runCatching { cachedFile.value?.delete() }
        }
    }

    val ratio = screenWidth.coerceAtLeast(1).toFloat() / screenHeight.coerceAtLeast(1).toFloat()
    val shape = RoundedCornerShape(20.dp)
    val loaded = preview

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar"
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Recortar para pantalla",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Se guardará a $screenWidth × $screenHeight px",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        error != null -> Column(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No se pudo abrir la imagen",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = error ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        loaded == null -> CircularProgressIndicator()

                        else -> BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            val frameH = minOf(maxHeight, maxWidth / ratio)
                            val frameW = frameH * ratio
                            Box(
                                modifier = Modifier
                                    .size(frameW, frameH)
                                    .clip(shape)
                                    .background(Color.Black)
                                    .onSizeChanged { frameSize = it }
                                    .pointerInput(loaded, frameSize) {
                                        if (frameSize.width <= 0 || frameSize.height <= 0) {
                                            return@pointerInput
                                        }
                                        detectTransformGestures { centroid, pan, gestureZoom, _ ->
                                            val fw = frameSize.width.toFloat()
                                            val fh = frameSize.height.toFloat()
                                            val iw = loaded.width.toFloat()
                                            val ih = loaded.height.toFloat()
                                            val baseScale = max(fw / iw, fh / ih)
                                            val oldZoom = zoom
                                            val newZoom = (oldZoom * gestureZoom).coerceIn(1f, 6f)
                                            val oldScale = baseScale * oldZoom
                                            val newScale = baseScale * newZoom
                                            val oldCropW = (fw / oldScale).coerceAtMost(iw)
                                            val oldCropH = (fh / oldScale).coerceAtMost(ih)
                                            val oldLeft = centerX * iw - oldCropW / 2f
                                            val oldTop = centerY * ih - oldCropH / 2f
                                            val focusX = oldLeft + centroid.x / oldScale
                                            val focusY = oldTop + centroid.y / oldScale
                                            val newCropW = (fw / newScale).coerceAtMost(iw)
                                            val newCropH = (fh / newScale).coerceAtMost(ih)
                                            val rawCx = (focusX - centroid.x / newScale + newCropW / 2f) / iw -
                                                pan.x / (newScale * iw)
                                            val rawCy = (focusY - centroid.y / newScale + newCropH / 2f) / ih -
                                                pan.y / (newScale * ih)
                                            val halfW = newCropW / iw / 2f
                                            val halfH = newCropH / ih / 2f
                                            zoom = newZoom
                                            centerX = rawCx.coerceIn(halfW, 1f - halfW)
                                            centerY = rawCy.coerceIn(halfH, 1f - halfH)
                                        }
                                    }
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val iw = loaded.width.toFloat()
                                    val ih = loaded.height.toFloat()
                                    val cw = size.width
                                    val ch = size.height
                                    if (cw <= 0f || ch <= 0f || iw <= 0f || ih <= 0f) return@Canvas
                                    val baseScale = max(cw / iw, ch / ih)
                                    val scale = baseScale * zoom
                                    val cropW = (cw / scale).coerceAtMost(iw)
                                    val cropH = (ch / scale).coerceAtMost(ih)
                                    val left = (centerX * iw - cropW / 2f)
                                        .coerceIn(0f, max(0f, iw - cropW))
                                    val top = (centerY * ih - cropH / 2f)
                                        .coerceIn(0f, max(0f, ih - cropH))
                                    drawImage(
                                        image = loaded,
                                        srcOffset = IntOffset.Zero,
                                        srcSize = IntSize(loaded.width, loaded.height),
                                        dstOffset = IntOffset(
                                            (-left * scale).roundToInt(),
                                            (-top * scale).roundToInt()
                                        ),
                                        dstSize = IntSize(
                                            (iw * scale).roundToInt().coerceAtLeast(1),
                                            (ih * scale).roundToInt().coerceAtLeast(1)
                                        ),
                                        filterQuality = FilterQuality.Medium
                                    )
                                    val grid = Color.White.copy(alpha = 0.28f)
                                    val stroke = 1.dp.toPx()
                                    for (i in 1..2) {
                                        val x = cw * i / 3f
                                        drawLine(grid, Offset(x, 0f), Offset(x, ch), strokeWidth = stroke)
                                        val y = ch * i / 3f
                                        drawLine(grid, Offset(0f, y), Offset(cw, y), strokeWidth = stroke)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .border(1.5.dp, Color.White.copy(alpha = 0.8f), shape)
                                )
                            }
                        }
                    }
                }

                if (loaded != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Zoom",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Slider(
                            value = zoom,
                            onValueChange = { value ->
                                val z = value.coerceIn(1f, 6f)
                                zoom = z
                                if (frameSize.width > 0 && frameSize.height > 0) {
                                    centerX = clampAxisCenter(
                                        value = centerX,
                                        horizontal = true,
                                        frameW = frameSize.width.toFloat(),
                                        frameH = frameSize.height.toFloat(),
                                        imgW = loaded.width.toFloat(),
                                        imgH = loaded.height.toFloat(),
                                        zoom = z
                                    )
                                    centerY = clampAxisCenter(
                                        value = centerY,
                                        horizontal = false,
                                        frameW = frameSize.width.toFloat(),
                                        frameH = frameSize.height.toFloat(),
                                        imgW = loaded.width.toFloat(),
                                        imgH = loaded.height.toFloat(),
                                        zoom = z
                                    )
                                }
                            },
                            valueRange = 1f..6f,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                        Text(
                            text = String.format(Locale.getDefault(), "%.1f×", zoom),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(42.dp),
                            textAlign = TextAlign.End
                        )
                    }
                    Text(
                        text = "Arrastra la foto para encuadrar la sección que quieres destacar. También puedes usar el zoom.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = { onConfirm(centerX, centerY, zoom) },
                        enabled = loaded != null,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Añadir recorte", maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun clampAxisCenter(
    value: Float,
    horizontal: Boolean,
    frameW: Float,
    frameH: Float,
    imgW: Float,
    imgH: Float,
    zoom: Float
): Float {
    if (frameW <= 0f || frameH <= 0f || imgW <= 0f || imgH <= 0f) return value
    val baseScale = max(frameW / imgW, frameH / imgH)
    val fraction = if (horizontal) {
        (frameW / (baseScale * zoom)).coerceAtMost(imgW) / imgW
    } else {
        (frameH / (baseScale * zoom)).coerceAtMost(imgH) / imgH
    }
    val half = fraction / 2f
    return value.coerceIn(half, 1f - half)
}
