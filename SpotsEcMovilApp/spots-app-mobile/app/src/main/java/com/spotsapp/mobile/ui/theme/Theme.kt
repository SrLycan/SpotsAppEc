package com.spotsapp.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Esquema claro — el que usa la app en la práctica (sección 2 del brief: blanco/negro/grises).
private val LightColors = lightColorScheme(
    primary = SpotsBlack,
    onPrimary = SpotsTextOnBlack,
    primaryContainer = SpotsSurfaceSoft,
    onPrimaryContainer = SpotsBlack,
    secondary = SpotsBlackSecondary,
    onSecondary = SpotsTextOnBlack,
    background = SpotsBackground,
    onBackground = SpotsTextPrimary,
    surface = SpotsSurface,
    onSurface = SpotsTextPrimary,
    surfaceVariant = SpotsSurfaceSoft,
    onSurfaceVariant = SpotsTextSecondary,
    outline = SpotsBorder,
    error = SpotsError,
    onError = SpotsTextOnBlack
)

// Esquema oscuro — misma lógica monocromática pero invertida, en vez de dejar los valores
// por defecto de Material (que arrastraban el verde antiguo).
private val DarkColors = darkColorScheme(
    primary = SpotsTextOnBlack,
    onPrimary = SpotsBlack,
    background = SpotsBlack,
    onBackground = SpotsTextOnBlack,
    surface = SpotsBlackSecondary,
    onSurface = SpotsTextOnBlack,
    surfaceVariant = SpotsBlackSecondary,
    onSurfaceVariant = Color(0xFFB3B3B3),
    outline = Color(0xFF3A3A3A),
    error = SpotsError,
    onError = SpotsTextOnBlack
)

@Composable
fun SpotsAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SpotsTypography,
        shapes = SpotsShapes,
        content = content
    )
}