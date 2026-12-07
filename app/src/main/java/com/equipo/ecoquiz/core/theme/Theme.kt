package com.equipo.ecoquiz.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val EcoGreen = Color(0xFF1B8A5A)
val EcoGreenLight = Color(0xFF4ADE9A)
val EcoGreenDark = Color(0xFF0A472D)
val EcoTeal = Color(0xFF0D9488)
val EcoCream = Color(0xFFEDF4F0)
val EcoSurfaceDark = Color(0xFF08140E)

val CategoryAccentAll = Color(0xFF10B981)
val CategoryAccentRecycling = Color(0xFF22C55E)
val CategoryAccentEnergy = Color(0xFF0EA5E9)
val CategoryAccentHabits = Color(0xFFF59E0B)

private val LightColors = lightColorScheme(
    primary = EcoGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3F2E2),
    onPrimaryContainer = Color(0xFF073320),
    secondary = EcoTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF083A36),
    background = EcoCream,
    surface = Color(0xFFF7FBF8),
    surfaceVariant = Color(0xFFE0ECE5),
    onSurface = Color(0xFF0E1D15),
    onSurfaceVariant = Color(0xFF465E51),
    outlineVariant = Color(0xFFC5D8CD)
)

private val DarkColors = darkColorScheme(
    primary = EcoGreenLight,
    onPrimary = Color(0xFF032A18),
    primaryContainer = Color(0xFF0F3D29),
    onPrimaryContainer = Color(0xFFCFFCE5),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF103734),
    onSecondaryContainer = Color(0xFFCCFBF1),
    background = EcoSurfaceDark,
    surface = Color(0xFF0E1E16),
    surfaceVariant = Color(0xFF193025),
    onSurface = Color(0xFFECF7F0),
    onSurfaceVariant = Color(0xFF9AB4A6),
    outlineVariant = Color(0xFF264033)
)

// Optical typography scale: negative tracking on large display/headlines, positive on small labels
private val EcoTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.25).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.7.sp
    )
)

@Composable
fun EcoQuizTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = EcoTypography,
        content = content
    )
}
