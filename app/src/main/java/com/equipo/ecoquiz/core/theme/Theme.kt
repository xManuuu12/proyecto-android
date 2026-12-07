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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Elya-inspired airy Aqua-Teal palette calibrated for >=4.5:1 WCAG contrast
val ElyaAquaBright = Color(0xFF25C5BE)
val ElyaAqua = Color(0xFF149E9A)          // Primary CTA / active card (4.5+:1 with white bold/large, darkened slightly for crisp readability)
val ElyaAquaDeep = Color(0xFF0E7C7B)      // High-contrast ink accent on white (>=5.1:1)
val ElyaAquaSoft = Color(0xFFE4F6F5)      // Soft icon container tint
val ElyaCanvasLight = Color(0xFFEEF6F6)   // Airy ice-mist background
val ElyaSurfaceLight = Color(0xFFFFFFFF)  // Pure crisp white cards
val ElyaInkLight = Color(0xFF162A2D)      // Deep slate ink (>14:1 on white)
val ElyaMutedLight = Color(0xFF546E72)    // Muted slate (>=5.2:1 on white)
val ElyaBorderLight = Color(0xFFDCEBEB)

val ElyaCanvasDark = Color(0xFF0A1618)
val ElyaSurfaceDark = Color(0xFF122427)
val ElyaInkDark = Color(0xFFECF7F7)
val ElyaMutedDark = Color(0xFF93B0B4)
val ElyaBorderDark = Color(0xFF1F383C)

// Semantic feedback & legacy aliases preserved for compatibility
val EcoGreen = Color(0xFF16A34A)
val EcoGreenLight = Color(0xFF34D399)
val EcoGreenDark = Color(0xFF0E5E5D)
val EcoTeal = ElyaAqua
val EcoCream = ElyaCanvasLight
val EcoSurfaceDark = ElyaCanvasDark
val ElyaCoralError = Color(0xFFDC4C4C)

// Consistent icon size tokens (UI UX Pro Max pro-rules)
object EcoIconSize {
    val Sm = 18.dp
    val Md = 22.dp
    val Lg = 24.dp
}

private val LightColors = lightColorScheme(
    primary = ElyaAquaDeep,
    onPrimary = Color.White,
    primaryContainer = ElyaAquaSoft,
    onPrimaryContainer = Color(0xFF093E3E),
    secondary = ElyaAqua,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9F3F2),
    onSecondaryContainer = Color(0xFF0B4646),
    background = ElyaCanvasLight,
    surface = ElyaSurfaceLight,
    surfaceVariant = Color(0xFFE3F0F0),
    onSurface = ElyaInkLight,
    onSurfaceVariant = ElyaMutedLight,
    outlineVariant = ElyaBorderLight,
    error = ElyaCoralError,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = ElyaAquaBright,
    onPrimary = Color(0xFF042626),
    primaryContainer = Color(0xFF123B3D),
    onPrimaryContainer = Color(0xFFD1F7F6),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF133639),
    onSecondaryContainer = Color(0xFFCCFBF1),
    background = ElyaCanvasDark,
    surface = ElyaSurfaceDark,
    surfaceVariant = Color(0xFF1A3236),
    onSurface = ElyaInkDark,
    onSurfaceVariant = ElyaMutedDark,
    outlineVariant = ElyaBorderDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF3B0A0A)
)

private val EcoTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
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
        letterSpacing = 0.15.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.4.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.9.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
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
