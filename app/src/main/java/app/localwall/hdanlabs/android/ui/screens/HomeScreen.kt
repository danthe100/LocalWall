package app.localwall.hdanlabs.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.localwall.hdanlabs.android.data.AppSettings
import app.localwall.hdanlabs.android.data.Album
import app.localwall.hdanlabs.android.data.IntervalOptions
import app.localwall.hdanlabs.android.ui.MainViewModel
import app.localwall.hdanlabs.android.ui.PhotoImage
import app.localwall.hdanlabs.android.ui.components.EmptyState
import app.localwall.hdanlabs.android.ui.components.IconBadge
import app.localwall.hdanlabs.android.ui.components.ScreenHeader
import app.localwall.hdanlabs.android.ui.components.SectionCard
import app.localwall.hdanlabs.android.ui.components.SectionTitle
import app.localwall.hdanlabs.android.ui.components.SupportCard
import app.localwall.hdanlabs.android.ui.components.SwitchRow
import app.localwall.hdanlabs.android.ui.components.formatRelative
import app.localwall.hdanlabs.android.ui.components.intervalShort
import java.io.File

@Composable
fun HomeScreen(
    vm: MainViewModel,
    onOpenAlbums: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val library by vm.library.collectAsState()
    val busy by vm.busy.collectAsState()

    val active = library.album(settings.activeAlbumId)
    val current = library.images.firstOrNull { it.id == settings.currentImageId }
    val currentAlbum = current?.let { library.album(it.albumId) }
    val cropped = current?.let { File(vm.croppedPath(it.id)) }
    val heroPath = when {
        current != null && cropped != null && cropped.isFile -> cropped.absolutePath
        current != null -> vm.imagePath(current.fileName)
        active != null -> vm.coverPath(active.id)
        else -> null
    }
    val heroLabel = when {
        current != null -> "FONDO ACTUAL"
        active != null -> "ÁLBUM ACTIVO"
        else -> "SIN FONDOS"
    }
    val heroTitle = when {
        current != null -> currentAlbum?.name ?: active?.name ?: "Fondo actual"
        active != null -> active.name
        else -> "Añade tu primera foto"
    }
    val heroSubtitle = when {
        current != null -> "Aplicado ${formatRelative(settings.lastChangeAt)}"
        active != null -> {
            val count = library.imagesOf(active.id).size
            if (count == 0) "Este álbum aún no tiene fotos"
            else "$count ${if (count == 1) "foto" else "fotos"} · Pulsa «Siguiente fondo»"
        }
        else -> "Crea un álbum y añade las fotos que quieras usar"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            ScreenHeader(
                title = "LocalWall",
                subtitle = "Tus fotos. Tus fondos. Tú decides."
            )
        }
        item {
            HeroCard(
                path = heroPath,
                label = heroLabel,
                title = heroTitle,
                subtitle = heroSubtitle,
                version = settings.lastChangeAt,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = vm::applyNext,
                    enabled = busy == null,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Siguiente fondo", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onOpenAlbums,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Álbumes")
                }
            }
        }
        item {
            SectionTitle(
                text = "Rotación automática",
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
        item {
            SectionCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                RotationControls(vm = vm, settings = settings)
            }
        }
        item {
            SectionTitle(
                text = "Álbum activo",
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
        item {
            if (library.albums.isEmpty()) {
                SectionCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    EmptyState(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = "Sin álbumes",
                        message = "Crea un álbum para organizar tus fondos.",
                        actionLabel = "Crear álbum",
                        onAction = onOpenAlbums,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                SectionCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    library.albums.forEach { album ->
                        ActiveAlbumRow(
                            album = album,
                            photoCount = library.imagesOf(album.id).size,
                            selected = album.id == settings.activeAlbumId,
                            coverPath = vm.coverPath(album.id),
                            onSelect = { vm.setActiveAlbum(album.id) }
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onOpenAlbums)
                            .padding(horizontal = 4.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Gestionar álbumes",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        item {
            SectionTitle(
                text = "Accesos rápidos",
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
        item {
            SectionCard(
                modifier = Modifier.padding(horizontal = 20.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
            ) {
                QuickTip("Widgets: mantén pulsado el escritorio, toca Widgets y elige LocalWall para añadir el combinado o los 1×1.")
                QuickTip("Atajos: mantén pulsado el icono de la app para cambiar el fondo o el álbum.")
                QuickTip("Mosaico: añade «Siguiente fondo» desde los ajustes rápidos.")
                QuickTip("Copia: guarda tus álbumes, fotos y ajustes desde la pestaña Copia.")
            }
        }
        item {
            SectionTitle(
                text = "Apoyar el proyecto",
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
        item {
            SupportCard(modifier = Modifier.padding(horizontal = 20.dp))
        }
    }
}

@Composable
private fun HeroCard(
    path: String?,
    label: String,
    title: String,
    subtitle: String,
    version: Any?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        if (path != null) {
            PhotoImage(
                path = path,
                contentDescription = "Vista del fondo de pantalla",
                modifier = Modifier.matchParentSize(),
                targetPx = 1600,
                version = version
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wallpaper,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.32f),
                    modifier = Modifier.size(96.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.42f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.86f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RotationControls(
    vm: MainViewModel,
    settings: AppSettings
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(Icons.Rounded.Refresh)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Rotación automática",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (settings.rotationEnabled) {
                        "Cada ${IntervalOptions.label(settings.intervalMinutes).lowercase()} · ${
                            if (settings.shuffle) "aleatorio" else "en orden"
                        }"
                    } else {
                        "En pausa · cambia el fondo a mano"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = settings.rotationEnabled,
                onCheckedChange = vm::setRotationEnabled
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Column(Modifier.padding(vertical = 14.dp)) {
            Text(
                text = "Cambiar cada",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IntervalOptions.values.forEach { minutes ->
                    val selected = settings.intervalMinutes == minutes
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .clickable { vm.setInterval(minutes) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = intervalShort(minutes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        SwitchRow(
            title = "Orden aleatorio",
            subtitle = "Elige una foto al azar en cada cambio",
            checked = settings.shuffle,
            onCheckedChange = vm::setShuffle
        )
        SwitchRow(
            title = "Pantalla de bloqueo",
            subtitle = "Usa el mismo fondo en el bloqueo y en el escritorio",
            checked = settings.lockScreen,
            onCheckedChange = vm::setLockScreen
        )
    }
}

@Composable
private fun ActiveAlbumRow(
    album: Album,
    photoCount: Int,
    selected: Boolean,
    coverPath: String?,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onSelect)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            if (coverPath != null) {
                PhotoImage(
                    path = coverPath,
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    targetPx = 256
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Photo,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = album.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (photoCount == 0) "Sin fotos" else "$photoCount ${if (photoCount == 1) "foto" else "fotos"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

@Composable
private fun QuickTip(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
