package app.localwall.hdanlabs.android.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.localwall.hdanlabs.android.data.ScaleMode
import app.localwall.hdanlabs.android.ui.MainViewModel
import app.localwall.hdanlabs.android.ui.PhotoImage
import app.localwall.hdanlabs.android.ui.components.ScreenHeader
import app.localwall.hdanlabs.android.ui.components.SectionCard
import app.localwall.hdanlabs.android.ui.components.SectionTitle
import app.localwall.hdanlabs.android.ui.components.SegmentedSelector
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun EffectsScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val library by vm.library.collectAsState()
    val busy by vm.busy.collectAsState()

    val current = library.images.firstOrNull { it.id == settings.currentImageId }
    val previewPath = current?.let { vm.imagePath(it.fileName) }
        ?: settings.activeAlbumId?.let { vm.coverPath(it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            title = "Efectos del fondo",
            subtitle = "Ajusta cómo se ve la imagen al aplicarla",
            onBack = onBack
        )
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                if (previewPath != null) {
                    PhotoImage(
                        path = previewPath,
                        contentDescription = "Vista previa de los efectos",
                        modifier = Modifier
                            .matchParentSize()
                            .blur((settings.blur * 18f).dp),
                        targetPx = 1280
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
                            modifier = Modifier.size(84.dp)
                        )
                    }
                }
                val dimAlpha = settings.dim.coerceIn(0f, 0.85f)
                if (dimAlpha > 0.004f) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = dimAlpha))
                    )
                }
                if (settings.vignette > 0.01f) {
                    val vignette = settings.vignette.coerceIn(0f, 0.9f)
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .drawBehind {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colorStops = arrayOf(
                                            0f to Color.Transparent,
                                            0.55f to Color.Black.copy(alpha = vignette * 0.35f),
                                            1f to Color.Black.copy(alpha = vignette)
                                        ),
                                        center = center,
                                        radius = max(size.width, size.height) * 0.78f
                                    )
                                )
                            }
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.42f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "VISTA PREVIA",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Vista aproximada. El resultado final se aplica al cambiar de fondo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            SectionTitle("Ajuste a pantalla")
            SectionCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    text = "Cómo encajar la foto",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                SegmentedSelector(
                    options = listOf("Rellenar", "Ajustar"),
                    selectedIndex = settings.scaleMode.ordinal,
                    onSelect = { vm.setScaleMode(ScaleMode.entries[it]) }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (settings.scaleMode == ScaleMode.FILL) {
                        "Recorta la imagen para llenar toda la pantalla, sin bordes."
                    } else {
                        "Muestra la imagen completa y rellena los bordes con una copia desenfocada."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SectionTitle("Efectos")
            SectionCard {
                EffectSlider(
                    title = "Oscurecer",
                    description = "Añade un velo negro para que los iconos se lean mejor",
                    value = settings.dim,
                    onValueChange = vm::setDim
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                EffectSlider(
                    title = "Desenfoque",
                    description = "Suaviza los detalles del fondo",
                    value = settings.blur,
                    onValueChange = vm::setBlur
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                EffectSlider(
                    title = "Viñeta",
                    description = "Oscurece las esquinas de la pantalla",
                    value = settings.vignette,
                    onValueChange = vm::setVignette
                )
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { current?.let { vm.applyImage(it.id) } },
                enabled = current != null && busy == null,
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
                Text("Aplicar al fondo actual", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (current != null) {
                    "También se aplicarán automáticamente en los próximos cambios de fondo."
                } else {
                    "Elige un fondo en Inicio para aplicarlo con estos efectos."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun EffectSlider(
    title: String,
    description: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${(value * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
