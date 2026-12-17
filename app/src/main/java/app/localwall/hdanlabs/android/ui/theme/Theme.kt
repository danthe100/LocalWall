package app.localwall.hdanlabs.android.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import app.localwall.hdanlabs.android.data.AppSettings
import app.localwall.hdanlabs.android.data.CornerStyle
import app.localwall.hdanlabs.android.data.ThemeMode

@Composable
fun LocalWallTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colorScheme = remember(
        dark,
        settings.dynamicColor,
        settings.accentHue,
        settings.amoled
    ) {
        buildColorScheme(context, settings, dark)
    }
    val shapes = remember(settings.cornerStyle) { shapesFor(settings.cornerStyle) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = shapes,
        content = content
    )
}

private fun buildColorScheme(context: Context, settings: AppSettings, dark: Boolean): ColorScheme {
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    if (settings.dynamicColor && dynamicSupported) {
        val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return if (dark && settings.amoled) scheme.withAmoled() else scheme
    }
    val hue = ((settings.accentHue % 360f) + 360f) % 360f
    return if (dark) darkSchemeForHue(hue, settings.amoled) else lightSchemeForHue(hue)
}

private fun ColorScheme.withAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF060807),
    surfaceContainer = Color(0xFF0C0F0E),
    surfaceContainerHigh = Color(0xFF141716),
    surfaceContainerHighest = Color(0xFF1B1F1D),
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF2A2F2C)
)

private fun darkSchemeForHue(hue: Float, amoled: Boolean): ColorScheme {
    val tertiaryHue = (hue + 60f) % 360f
    val base = darkColorScheme(
        primary = hslColor(hue, 0.72f, 0.72f),
        onPrimary = hslColor(hue, 0.55f, 0.12f),
        primaryContainer = hslColor(hue, 0.50f, 0.28f),
        onPrimaryContainer = hslColor(hue, 0.75f, 0.90f),
        secondary = hslColor(hue, 0.30f, 0.72f),
        onSecondary = hslColor(hue, 0.30f, 0.14f),
        secondaryContainer = hslColor(hue, 0.26f, 0.27f),
        onSecondaryContainer = hslColor(hue, 0.40f, 0.90f),
        tertiary = hslColor(tertiaryHue, 0.52f, 0.74f),
        onTertiary = hslColor(tertiaryHue, 0.40f, 0.14f),
        tertiaryContainer = hslColor(tertiaryHue, 0.38f, 0.29f),
        onTertiaryContainer = hslColor(tertiaryHue, 0.55f, 0.90f),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = hslColor(hue, 0.10f, 0.070f),
        onBackground = hslColor(hue, 0.10f, 0.92f),
        surface = hslColor(hue, 0.09f, 0.080f),
        onSurface = hslColor(hue, 0.10f, 0.92f),
        surfaceVariant = hslColor(hue, 0.11f, 0.17f),
        onSurfaceVariant = hslColor(hue, 0.12f, 0.80f),
        outline = hslColor(hue, 0.10f, 0.56f),
        outlineVariant = hslColor(hue, 0.10f, 0.29f),
        scrim = Color.Black,
        inverseSurface = hslColor(hue, 0.08f, 0.90f),
        inverseOnSurface = hslColor(hue, 0.08f, 0.14f),
        inversePrimary = hslColor(hue, 0.62f, 0.36f)
    ).copy(
        surfaceContainerLowest = hslColor(hue, 0.08f, 0.040f),
        surfaceContainerLow = hslColor(hue, 0.08f, 0.100f),
        surfaceContainer = hslColor(hue, 0.08f, 0.125f),
        surfaceContainerHigh = hslColor(hue, 0.08f, 0.155f),
        surfaceContainerHighest = hslColor(hue, 0.08f, 0.195f),
        surfaceBright = hslColor(hue, 0.08f, 0.25f),
        surfaceDim = hslColor(hue, 0.08f, 0.07f)
    )
    return if (amoled) base.withAmoled() else base
}

private fun lightSchemeForHue(hue: Float): ColorScheme {
    val tertiaryHue = (hue + 60f) % 360f
    return lightColorScheme(
        primary = hslColor(hue, 0.62f, 0.34f),
        onPrimary = Color.White,
        primaryContainer = hslColor(hue, 0.55f, 0.86f),
        onPrimaryContainer = hslColor(hue, 0.70f, 0.17f),
        secondary = hslColor(hue, 0.30f, 0.42f),
        onSecondary = Color.White,
        secondaryContainer = hslColor(hue, 0.32f, 0.88f),
        onSecondaryContainer = hslColor(hue, 0.45f, 0.17f),
        tertiary = hslColor(tertiaryHue, 0.45f, 0.38f),
        onTertiary = Color.White,
        tertiaryContainer = hslColor(tertiaryHue, 0.45f, 0.88f),
        onTertiaryContainer = hslColor(tertiaryHue, 0.50f, 0.17f),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = hslColor(hue, 0.28f, 0.985f),
        onBackground = hslColor(hue, 0.18f, 0.11f),
        surface = hslColor(hue, 0.28f, 0.985f),
        onSurface = hslColor(hue, 0.18f, 0.11f),
        surfaceVariant = hslColor(hue, 0.22f, 0.90f),
        onSurfaceVariant = hslColor(hue, 0.12f, 0.32f),
        outline = hslColor(hue, 0.10f, 0.50f),
        outlineVariant = hslColor(hue, 0.14f, 0.80f),
        scrim = Color.Black,
        inverseSurface = hslColor(hue, 0.14f, 0.16f),
        inverseOnSurface = hslColor(hue, 0.14f, 0.95f),
        inversePrimary = hslColor(hue, 0.65f, 0.75f)
    ).copy(
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = hslColor(hue, 0.25f, 0.965f),
        surfaceContainer = hslColor(hue, 0.25f, 0.945f),
        surfaceContainerHigh = hslColor(hue, 0.22f, 0.92f),
        surfaceContainerHighest = hslColor(hue, 0.20f, 0.895f),
        surfaceBright = hslColor(hue, 0.25f, 0.985f),
        surfaceDim = hslColor(hue, 0.20f, 0.88f)
    )
}

private fun shapesFor(style: CornerStyle): Shapes = when (style) {
    CornerStyle.SOFT -> Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(18.dp),
        extraLarge = RoundedCornerShape(22.dp)
    )
    CornerStyle.ROUND -> Shapes(
        extraSmall = RoundedCornerShape(12.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(32.dp)
    )
    CornerStyle.COMPACT -> Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(8.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(16.dp)
    )
}

/** Converts an HSL color (hue in degrees, saturation and lightness in 0..1) to sRGB. */
fun hslColor(
    hue: Float,
    saturation: Float,
    lightness: Float,
    alpha: Float = 1f
): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0f, 1f)
    val l = lightness.coerceIn(0f, 1f)
    val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
    val hp = h / 60f
    val x = c * (1f - kotlin.math.abs(hp % 2f - 1f))
    val (r1, g1, b1) = when (hp.toInt()) {
        0 -> Triple(c, x, 0f)
        1 -> Triple(x, c, 0f)
        2 -> Triple(0f, c, x)
        3 -> Triple(0f, x, c)
        4 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val m = l - c / 2f
    return Color(r1 + m, g1 + m, b1 + m, alpha)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
