package app.localwall.hdanlabs.android.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.localwall.hdanlabs.android.data.CornerStyle
import app.localwall.hdanlabs.android.data.ThemeMode
import app.localwall.hdanlabs.android.ui.MainViewModel
import app.localwall.hdanlabs.android.ui.components.ScreenHeader
import app.localwall.hdanlabs.android.ui.components.SectionCard
import app.localwall.hdanlabs.android.ui.components.SectionTitle
import app.localwall.hdanlabs.android.ui.components.SegmentedSelector
import app.localwall.hdanlabs.android.ui.components.SwitchRow
import app.localwall.hdanlabs.android.ui.theme.hslColor
import kotlin.math.abs
import kotlin.math.roundToInt

private val HuePresets = listOf(4f, 28f, 48f, 115f, 160f, 210f, 258f, 320f)

@Composable
fun AppearanceScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicActive = settings.dynamicColor && dynamicAvailable
    val darkTheme = isSystemInDarkTheme()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            title = "Apariencia",
            subtitle = "Elige cómo se ve LocalWall",
            onBack = onBack
        )
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            AppearancePreview()

            SectionTitle("Tema")
            SectionCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    text = "Modo de color",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                SegmentedSelector(
                    options = listOf("Sistema", "Claro", "Oscuro"),
                    selectedIndex = settings.themeMode.ordinal,
                    onSelect = { vm.setThemeMode(ThemeMode.entries[it]) }
                )
            }

            SectionTitle("Color de acento")
            SectionCard {
                SwitchRow(
                    title = "Color dinámico (Material You)",
                    subtitle = if (dynamicAvailable) {
                        "Toma los colores de tu fondo de pantalla"
                    } else {
                        "Disponible en Android 12 o superior"
                    },
                    checked = dynamicActive,
                    onCheckedChange = { vm.setDynamicColor(it) },
                    enabled = dynamicAvailable
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Column(
                    modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Tono personalizado",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = if (dynamicActive) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${settings.accentHue.roundToInt()}°",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = if (dynamicActive) {
                            "Toca un tono o mueve el deslizador para usar tu propio color."
                        } else {
                            "Desliza para cambiar el color de toda la interfaz."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = settings.accentHue,
                        onValueChange = { vm.setAccentHue(it) },
                        valueRange = 0f..360f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HuePresets.forEach { hue ->
                            val selected = !dynamicActive && abs(settings.accentHue - hue) < 4f
                            val swatch = hslColor(hue, 0.68f, if (darkTheme) 0.62f else 0.42f)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .semantics {
                                        contentDescription = "Tono ${hue.roundToInt()} grados"
                                    }
                                    .clickable { vm.setAccentHue(hue) }
                            )
                        }
                    }
                }
            }

            SectionTitle("Forma y diseño")
            SectionCard {
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Text(
                        text = "Bordes",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Redondeo de tarjetas, botones y miniaturas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    SegmentedSelector(
                        options = listOf("Suaves", "Redondeados", "Compactos"),
                        selectedIndex = settings.cornerStyle.ordinal,
                        onSelect = { vm.setCornerStyle(CornerStyle.entries[it]) }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Text(
                        text = "Cuadrícula de álbumes",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Número de columnas en la pestaña Álbumes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    SegmentedSelector(
                        options = listOf("2 columnas", "3 columnas"),
                        selectedIndex = settings.albumGridColumns - 2,
                        onSelect = { vm.setGridColumns(it + 2) }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                SwitchRow(
                    title = "Fondo AMOLED",
                    subtitle = "Usa negro puro en el tema oscuro para ahorrar batería",
                    checked = settings.amoled,
                    onCheckedChange = vm::setAmoled
                )
            }

            Spacer(Modifier.height(18.dp))
            OutlinedButton(
                onClick = vm::resetAppearance,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Restablecer apariencia", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AppearancePreview() {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wallpaper,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "VISTA PREVIA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    )
                    Text(
                        text = "Así se ve tu interfaz",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Botón principal",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(vertical = 10.dp, horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Secundario",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
