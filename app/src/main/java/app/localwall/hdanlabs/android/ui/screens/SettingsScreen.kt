package app.localwall.hdanlabs.android.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.localwall.hdanlabs.android.ui.MainViewModel
import app.localwall.hdanlabs.android.ui.components.NavRow
import app.localwall.hdanlabs.android.ui.components.ScreenHeader
import app.localwall.hdanlabs.android.ui.components.SectionCard
import app.localwall.hdanlabs.android.ui.components.SectionTitle
import app.localwall.hdanlabs.android.ui.components.SupportCard
import app.localwall.hdanlabs.android.ui.components.SwitchRow

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onOpenAppearance: () -> Unit,
    onOpenEffects: () -> Unit
) {
    val settings by vm.settings.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            title = "Ajustes",
            subtitle = "Personaliza LocalWall a tu gusto"
        )
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            SectionTitle("Diseño")
            SectionCard {
                NavRow(
                    title = "Apariencia",
                    subtitle = "Tema, color, AMOLED, bordes y cuadrícula",
                    icon = Icons.Rounded.Palette,
                    onClick = onOpenAppearance
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                NavRow(
                    title = "Efectos del fondo",
                    subtitle = "Relleno, desenfoque, oscurecido y viñeta",
                    icon = Icons.Rounded.Tune,
                    onClick = onOpenEffects
                )
            }

            SectionTitle("Rotación")
            SectionCard {
                SwitchRow(
                    title = "Rotación automática",
                    subtitle = "Cambia el fondo con la frecuencia elegida en Inicio",
                    checked = settings.rotationEnabled,
                    onCheckedChange = vm::setRotationEnabled
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                SwitchRow(
                    title = "Orden aleatorio",
                    subtitle = "Elige una foto al azar en cada cambio",
                    checked = settings.shuffle,
                    onCheckedChange = vm::setShuffle
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                SwitchRow(
                    title = "Pantalla de bloqueo",
                    subtitle = "Usa el mismo fondo en el bloqueo y en el escritorio",
                    checked = settings.lockScreen,
                    onCheckedChange = vm::setLockScreen
                )
            }

            SectionTitle("Apoyar el proyecto")
            SupportCard()

            SectionTitle("Acerca de")
            SectionCard {
                AboutRow(label = "Versión", value = "1.0.0")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                AboutRow(label = "Privacidad", value = "100 % local")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                AboutRow(label = "Anuncios y rastreo", value = "Ninguno")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                AboutRow(label = "Permisos", value = "Solo cambiar el fondo")
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "LocalWall funciona sin conexión. Tus fotos, álbumes y ajustes se quedan en tu dispositivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
