package app.localwall.hdanlabs.android.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.localwall.hdanlabs.android.ui.MainViewModel
import app.localwall.hdanlabs.android.ui.components.ScreenHeader
import app.localwall.hdanlabs.android.ui.components.SectionCard
import app.localwall.hdanlabs.android.ui.components.SectionTitle
import app.localwall.hdanlabs.android.ui.components.formatDateTime
import app.localwall.hdanlabs.android.ui.components.formatRelative
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupScreen(vm: MainViewModel) {
    val settings by vm.settings.collectAsState()
    val busy by vm.busy.collectAsState()
    val restoreReady by vm.restoreReady.collectAsState()

    val createLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) vm.createBackup(uri)
    }
    val openLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.stageRestore(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            title = "Copia de seguridad",
            subtitle = "Guarda o recupera tus álbumes, fotos y ajustes"
        )
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "ÚLTIMA COPIA",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                        Text(
                            text = if (settings.lastBackupAt > 0L) {
                                formatDateTime(settings.lastBackupAt)
                            } else {
                                "Todavía no has creado ninguna"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (settings.lastBackupAt > 0L) {
                            Text(
                                text = "Creada ${formatRelative(settings.lastBackupAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                    createLauncher.launch("localwall-$stamp.zip")
                },
                enabled = busy == null,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text("Crear copia de seguridad", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            FilledTonalButton(
                onClick = { openLauncher.launch(arrayOf("*/*")) },
                enabled = busy == null,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text("Restaurar desde archivo", fontWeight = FontWeight.SemiBold)
            }

            SectionTitle("Qué incluye")
            SectionCard {
                BackupInfoRow(
                    icon = Icons.Rounded.PhotoLibrary,
                    title = "Álbumes y fotos originales",
                    text = "Tus álbumes con las imágenes tal como las añadiste."
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                BackupInfoRow(
                    icon = Icons.Rounded.Wallpaper,
                    title = "Fondos recortados",
                    text = "Las versiones ya ajustadas a tu pantalla, listas para aplicar."
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                BackupInfoRow(
                    icon = Icons.Rounded.Tune,
                    title = "Ajustes de LocalWall",
                    text = "Tema, color, efectos, intervalo de rotación y álbum activo."
                )
            }

            SectionTitle("Antes de restaurar")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Al restaurar se reemplazarán los álbumes, las fotos y los ajustes actuales. LocalWall se cerrará y los datos se aplicarán al volver a abrirla.\n\nLas copias son archivos ZIP que se guardan donde tú elijas. La app no tiene permiso de Internet ni envía datos a ningún servidor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (restoreReady) {
        AlertDialog(
            onDismissRequest = { vm.cancelRestore() },
            icon = { Icon(Icons.Rounded.Restore, contentDescription = null) },
            title = { Text("Copia preparada") },
            text = {
                Text("Para aplicar la restauración, LocalWall se cerrará ahora. Vuelve a abrir la app y verás tus álbumes, fotos y ajustes restaurados.")
            },
            confirmButton = {
                TextButton(onClick = { vm.confirmRestoreAndExit() }) {
                    Text("Cerrar y restaurar")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.cancelRestore() }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun BackupInfoRow(
    icon: ImageVector,
    title: String,
    text: String
) {
    Row(
        modifier = Modifier.padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
