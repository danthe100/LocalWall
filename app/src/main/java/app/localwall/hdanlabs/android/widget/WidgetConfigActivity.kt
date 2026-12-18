package app.localwall.hdanlabs.android.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.localwall.hdanlabs.android.LocalWallApp
import app.localwall.hdanlabs.android.ui.theme.LocalWallTheme
import kotlin.math.roundToInt

/**
 * Configuration screen shown when placing a widget or when choosing
 * "Reconfigure" from the launcher. Lets the user tune surface transparency.
 */
class WidgetConfigActivity : ComponentActivity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        widgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        enableEdgeToEdge()
        val app = application as LocalWallApp
        val initialAlpha = WidgetPrefs.alpha(this, widgetId)
        val initialShowText = WidgetPrefs.showText(this, widgetId)
        val kind = WidgetViews.kindForProvider(
            AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)?.provider?.className
        ) ?: WidgetKind.BOTH

        setContent {
            val settings by app.prefs.state.collectAsState()
            LocalWallTheme(settings = settings) {
                WidgetConfigScreen(
                    kind = kind,
                    initialAlpha = initialAlpha,
                    initialShowText = initialShowText,
                    onCancel = { finish() },
                    onSave = { alpha, showText ->
                        WidgetPrefs.setAlpha(this, widgetId, alpha)
                        WidgetPrefs.setShowText(this, widgetId, showText)
                        WidgetViews.updateById(this, widgetId)
                        val result = Intent().putExtra(
                            AppWidgetManager.EXTRA_APPWIDGET_ID,
                            widgetId
                        )
                        setResult(RESULT_OK, result)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    kind: WidgetKind,
    initialAlpha: Float,
    initialShowText: Boolean,
    onCancel: () -> Unit,
    onSave: (Float, Boolean) -> Unit
) {
    var transparency by remember { mutableFloatStateOf((1f - initialAlpha).coerceIn(0f, 1f)) }
    var showText by remember { mutableStateOf(initialShowText) }
    val alpha = 1f - transparency
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = alpha)
    val iconColor = MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Text(
                text = "Personalizar widget",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = when (kind) {
                    WidgetKind.BOTH -> "Widget con los dos accesos: siguiente fondo y cambiar álbum."
                    WidgetKind.NEXT -> "Widget 1×1 para aplicar el siguiente fondo."
                    WidgetKind.ALBUM -> "Widget 1×1 para cambiar de álbum."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = "En Android 12 o superior los colores se adaptan a Material You. Ajusta la transparencia del fondo a tu gusto.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(Modifier.height(24.dp))
            WidgetPreview(
                kind = kind,
                surfaceColor = surfaceColor,
                iconColor = iconColor,
                showText = showText,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )
            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transparencia",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(transparency * 100).roundToInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = transparency,
                onValueChange = { transparency = it.coerceIn(0f, 1f) },
                valueRange = 0f..1f
            )
            Text(
                text = "0%: fondo opaco · 100%: solo iconos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Mostrar texto",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Muestra las etiquetas de cada acción en el widget.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = showText,
                    onCheckedChange = { showText = it }
                )
            }

            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = { onSave(alpha, showText) },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}

@Composable
private fun WidgetPreview(
    kind: WidgetKind,
    surfaceColor: Color,
    iconColor: Color,
    showText: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.tertiaryContainer
                    )
                )
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        when (kind) {
            WidgetKind.BOTH -> Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(surfaceColor)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PreviewAction(Icons.Rounded.SkipNext, if (showText) "Siguiente" else null, iconColor)
                Spacer(Modifier.width(22.dp))
                PreviewAction(Icons.Rounded.PhotoLibrary, if (showText) "Álbum" else null, iconColor)
            }
            WidgetKind.NEXT, WidgetKind.ALBUM -> Column(
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(surfaceColor),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (kind == WidgetKind.NEXT) {
                        Icons.Rounded.SkipNext
                    } else {
                        Icons.Rounded.PhotoLibrary
                    },
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(28.dp)
                )
                if (showText) {
                    Text(
                        text = if (kind == WidgetKind.NEXT) "Siguiente" else "Álbum",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String?,
    iconColor: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(22.dp)
        )
        if (label != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp
            )
        }
    }
}
