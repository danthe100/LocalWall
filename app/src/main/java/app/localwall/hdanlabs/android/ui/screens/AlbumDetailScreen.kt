package app.localwall.hdanlabs.android.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.localwall.hdanlabs.android.data.WallpaperImage
import app.localwall.hdanlabs.android.ui.MainViewModel
import app.localwall.hdanlabs.android.ui.PhotoImage
import app.localwall.hdanlabs.android.ui.components.EmptyState
import app.localwall.hdanlabs.android.ui.components.ScreenHeader

@Composable
fun AlbumDetailScreen(
    vm: MainViewModel,
    albumId: String,
    onBack: () -> Unit
) {
    val library by vm.library.collectAsState()
    val settings by vm.settings.collectAsState()
    val busy by vm.busy.collectAsState()

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) vm.importImages(albumId, uris)
    }
    val (screenWidth, screenHeight) = remember { vm.screenSize() }
    var cropSource by remember { mutableStateOf<Uri?>(null) }
    val cropPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { cropSource = it }
        }
    }
    val cropFallbackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) cropSource = uri
    }
    val openCropGallery = {
        val galleryIntent = Intent(
            Intent.ACTION_PICK,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        ).apply { type = "image/*" }
        try {
            cropPicker.launch(galleryIntent)
        } catch (_: ActivityNotFoundException) {
            cropFallbackPicker.launch("image/*")
        }
    }
    var deleteTarget by remember { mutableStateOf<WallpaperImage?>(null) }

    val album = library.album(albumId)
    if (album == null) {
        LaunchedEffect(albumId) { onBack() }
        return
    }

    val images = library.imagesOf(albumId)
    val isActive = settings.activeAlbumId == albumId
    val subtitle = when {
        images.isEmpty() -> "Sin fotos"
        isActive -> "${if (images.size == 1) "1 foto" else "${images.size} fotos"} · Álbum activo"
        else -> "${if (images.size == 1) "1 foto" else "${images.size} fotos"} · Toca una foto para aplicarla"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = album.name,
            subtitle = subtitle,
            onBack = onBack
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { picker.launch("image/*") },
                enabled = busy == null,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Añadir fotos", maxLines = 1)
            }
            FilledTonalButton(
                onClick = openCropGallery,
                enabled = busy == null,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Crop,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Recortar", maxLines = 1)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    if (isActive) vm.applyNext() else vm.setActiveAlbum(albumId)
                },
                enabled = busy == null,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = if (isActive) Icons.Rounded.Refresh else Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isActive) "Aplicar fondo" else "Usar álbum", maxLines = 1)
            }
        }

        if (images.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = "Este álbum está vacío",
                    message = "Añade fotos desde tu dispositivo o crea un recorte a pantalla. Se guardarán dentro de LocalWall y se ajustarán al tamaño de tu pantalla.",
                    actionLabel = "Añadir fotos",
                    onAction = { picker.launch("image/*") },
                    modifier = Modifier.padding(bottom = 40.dp)
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(images, key = { it.id }) { image ->
                    WallpaperTile(
                        path = vm.imagePath(image.fileName),
                        applied = settings.currentImageId == image.id,
                        onClick = { vm.applyImage(image.id) },
                        onDelete = { deleteTarget = image }
                    )
                }
            }
        }
    }

    cropSource?.let { uri ->
        CropEditorDialog(
            sourceUri = uri,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            onDismiss = { cropSource = null },
            onConfirm = { centerX, centerY, zoom ->
                vm.importCroppedImage(albumId, uri, centerX, centerY, zoom)
                cropSource = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("¿Eliminar esta foto?") },
            text = {
                Text("Se quitará de este álbum y del almacenamiento de LocalWall. Esta acción no se puede deshacer.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteImage(target.id)
                        deleteTarget = null
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun WallpaperTile(
    path: String,
    applied: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
    ) {
        PhotoImage(
            path = path,
            contentDescription = "Foto del álbum",
            modifier = Modifier.matchParentSize(),
            targetPx = 512
        )
        if (applied) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Fondo actual",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.48f))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Eliminar foto",
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
