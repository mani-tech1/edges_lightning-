package com.manish.edgelightning.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.manish.edgelightning.model.ThemeMode

/** Extra surface tokens that Material's colour scheme has no slot for. */
@Immutable
class EdgeColors(
    val card: Color,
    val raised: Color,
    val hairline: Color,
    val track: Color,
    val dark: Boolean
)

private val DarkEdge = EdgeColors(
    card = Color(0xFF15171C),
    raised = Color(0xFF1E2128),
    hairline = Color.White.copy(alpha = 0.07f),
    track = Color.White.copy(alpha = 0.09f),
    dark = true
)

private val LightEdge = EdgeColors(
    card = Color(0xFFFBFAF7),
    raised = Color(0xFFEDEAE3),
    hairline = Color.Black.copy(alpha = 0.08f),
    track = Color.Black.copy(alpha = 0.09f),
    dark = false
)

val LocalEdgeColors = staticCompositionLocalOf { DarkEdge }

/** The first lighting colour, adjusted to stay readable. Used for subtle "active" highlights. */
val LocalLightAccent = compositionLocalOf { Color(0xFF00E5FF) }

fun lightAccentOf(argb: Int, dark: Boolean): Color {
    // keep the hue of the lighting colour, but pull saturation and brightness into a calm, readable range
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(argb or 0xFF000000.toInt(), hsv)
    val sat = (hsv[1] * 0.62f).coerceIn(0f, 0.75f)
    val value = if (dark) hsv[2].coerceIn(0.62f, 0.92f) else hsv[2].coerceIn(0.35f, 0.62f)
    return Color.hsv(hsv[0], sat, value)
}

// Graphite surfaces with a warm brass accent: the app is about light, so the accent behaves like a lamp
// against a dark room rather than a neon sign. Greys carry a slight warmth so they sit well with the brass.
private val DarkColors = darkColorScheme(
    primary = Color(0xFFE0A85A),
    onPrimary = Color(0xFF261800),
    primaryContainer = Color(0xFF3A2B12),
    onPrimaryContainer = Color(0xFFF6DDB0),
    secondary = Color(0xFF7FB5A9),
    onSecondary = Color(0xFF06201B),
    background = Color(0xFF0D0E11),
    onBackground = Color(0xFFE9E7E2),
    surface = Color(0xFF15171C),
    onSurface = Color(0xFFE9E7E2),
    surfaceVariant = Color(0xFF1E2128),
    onSurfaceVariant = Color(0xFF9B978F),
    surfaceContainerLowest = Color(0xFF0D0E11),
    surfaceContainerLow = Color(0xFF111317),
    surfaceContainer = Color(0xFF15171C),
    surfaceContainerHigh = Color(0xFF1E2128),
    surfaceContainerHighest = Color(0xFF272B34),
    outline = Color.White.copy(alpha = 0.16f),
    outlineVariant = Color.White.copy(alpha = 0.07f),
    error = Color(0xFFE57F73)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF8A5A12),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF1DDB8),
    onPrimaryContainer = Color(0xFF2B1B02),
    secondary = Color(0xFF2F6F64),
    background = Color(0xFFF3F1EC),
    onBackground = Color(0xFF1D1C19),
    surface = Color(0xFFFBFAF7),
    onSurface = Color(0xFF1D1C19),
    surfaceVariant = Color(0xFFEDEAE3),
    onSurfaceVariant = Color(0xFF5F5B53),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F5F1),
    surfaceContainer = Color(0xFFFBFAF7),
    surfaceContainerHigh = Color(0xFFEFECE5),
    surfaceContainerHighest = Color(0xFFE6E2DA),
    outline = Color.Black.copy(alpha = 0.20f),
    outlineVariant = Color.Black.copy(alpha = 0.08f),
    error = Color(0xFFB3392E)
)

private val EdgeTypography: Typography = Typography().let { t ->
    t.copy(
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        labelSmall = t.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
    )
}

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

private fun withAccent(base: ColorScheme, accent: Color, dark: Boolean = true): ColorScheme {
    val a = if (dark) accent else lerp(accent, Color.Black, 0.38f)
    return base.copy(
        primary = a,
        onPrimary = if (a.luminance() > 0.28f) Color(0xFF16130C) else Color.White,
        primaryContainer = lerp(a, base.surface, 0.78f),
        onPrimaryContainer = base.onSurface
    )
}

@Composable
fun EdgeLightingTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    accent: Int? = null,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val base = if (dark) DarkColors else LightColors
    val scheme = if (accent != null) withAccent(base, Color(accent), dark) else base

    // keep status / navigation bar icons readable when the theme differs from the system theme
    val view = LocalView.current
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }

    CompositionLocalProvider(LocalEdgeColors provides (if (dark) DarkEdge else LightEdge)) {
        MaterialTheme(colorScheme = scheme, typography = EdgeTypography, content = content)
    }
}
