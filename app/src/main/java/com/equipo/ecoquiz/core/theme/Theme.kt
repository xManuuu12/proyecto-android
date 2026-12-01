package com.equipo.ecoquiz.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EcoGreen = Color(0xFF2E7D32)
val EcoGreenLight = Color(0xFF60AD5E)
val EcoGreenDark = Color(0xFF005005)
val EcoTeal = Color(0xFF00897B)
val EcoCream = Color(0xFFF4F8F4)
val EcoSurfaceDark = Color(0xFF121C14)

private val LightColors = lightColorScheme(
    primary = EcoGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = Color(0xFF0B3B0E),
    secondary = EcoTeal,
    onSecondary = Color.White,
    background = EcoCream,
    surface = Color.White,
    onSurface = Color(0xFF1B241C)
)

private val DarkColors = darkColorScheme(
    primary = EcoGreenLight,
    onPrimary = Color(0xFF003305),
    primaryContainer = EcoGreenDark,
    onPrimaryContainer = Color(0xFFC8E6C9),
    secondary = Color(0xFF4DB6AC),
    onSecondary = Color(0xFF003731),
    background = EcoSurfaceDark,
    surface = Color(0xFF1A261D),
    onSurface = Color(0xFFE6EFE7)
)

@Composable
fun EcoQuizTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
