package com.equipo.ecoquiz.core.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// Strong custom ease-out curve from emil-design-eng: cubic-bezier(0.23, 1, 0.32, 1)
val FluidEaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/**
 * Ambient layered botanical backdrop that gives translucent glass surfaces real depth
 * and specular contrast without distracting animated motion.
 */
@Composable
fun EcoGlassBackground(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable BoxScope.() -> Unit
) {
    val baseGradient = if (darkTheme) {
        listOf(Color(0xFF06110C), Color(0xFF0B1F16), Color(0xFF071510))
    } else {
        listOf(Color(0xFFE7F3EC), Color(0xFFF3F8F5), Color(0xFFE1F0EB))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(baseGradient))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topOrbCenter = Offset(x = size.width * 0.88f, y = size.height * 0.10f)
            val topOrbColor = if (darkTheme) {
                Color(0xFF2AD68B).copy(alpha = 0.22f)
            } else {
                Color(0xFF34D399).copy(alpha = 0.26f)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(topOrbColor, Color.Transparent),
                    center = topOrbCenter,
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = topOrbCenter
            )

            val midOrbCenter = Offset(x = size.width * 0.12f, y = size.height * 0.44f)
            val midOrbColor = if (darkTheme) {
                Color(0xFF0EA5E9).copy(alpha = 0.14f)
            } else {
                Color(0xFF38BDF8).copy(alpha = 0.18f)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(midOrbColor, Color.Transparent),
                    center = midOrbCenter,
                    radius = size.width * 0.68f
                ),
                radius = size.width * 0.68f,
                center = midOrbCenter
            )

            val bottomOrbCenter = Offset(x = size.width * 0.78f, y = size.height * 0.88f)
            val bottomOrbColor = if (darkTheme) {
                Color(0xFF14B8A6).copy(alpha = 0.16f)
            } else {
                Color(0xFF2DD4BF).copy(alpha = 0.20f)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(bottomOrbColor, Color.Transparent),
                    center = bottomOrbCenter,
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = bottomOrbCenter
            )
        }
        content()
    }
}

/**
 * Translucent glassmorphic surface with Apple-style bright top specular rim light
 * and calibrated ambient shadow depth.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accentColor: Color? = null,
    selected: Boolean = false,
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val darkTheme = isSystemInDarkTheme()
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 130, easing = FluidEaseOut),
        label = "glassCardPressScale"
    )

    val fillBrush = remember(darkTheme, accentColor, selected) {
        if (darkTheme) {
            val topTint = when {
                selected && accentColor != null -> accentColor.copy(alpha = 0.24f)
                else -> Color(0xFF1B3328).copy(alpha = 0.66f)
            }
            val bottomTint = when {
                selected && accentColor != null -> Color(0xFF0E2118).copy(alpha = 0.78f)
                else -> Color(0xFF0C1D15).copy(alpha = 0.58f)
            }
            Brush.verticalGradient(listOf(topTint, bottomTint))
        } else {
            val topTint = when {
                selected && accentColor != null -> Color.White.copy(alpha = 0.88f)
                else -> Color.White.copy(alpha = 0.76f)
            }
            val bottomTint = when {
                selected && accentColor != null -> accentColor.copy(alpha = 0.14f)
                else -> Color.White.copy(alpha = 0.54f)
            }
            Brush.verticalGradient(listOf(topTint, bottomTint))
        }
    }

    val borderBrush = remember(darkTheme, accentColor, selected) {
        if (selected && accentColor != null) {
            Brush.verticalGradient(
                listOf(
                    accentColor.copy(alpha = if (darkTheme) 0.85f else 0.75f),
                    accentColor.copy(alpha = if (darkTheme) 0.28f else 0.30f)
                )
            )
        } else if (darkTheme) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.26f),
                    Color.White.copy(alpha = 0.05f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color.White.copy(alpha = 0.28f)
                )
            )
        }
    }

    val shadowColor = if (darkTheme) {
        Color.Black.copy(alpha = 0.45f)
    } else {
        Color(0xFF0E3A26).copy(alpha = 0.11f)
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .then(clickableModifier),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderBrush)
    ) {
        Column(
            modifier = Modifier
                .background(fillBrush)
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Tactile press-down microinteraction (scale 0.97 on active press, 140ms custom ease-out).
 */
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = 140, easing = FluidEaseOut),
        label = "tactilePressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Non-blocking subtle entrance starting from scale(0.96) + opacity(0) — never scale(0).
 */
@Composable
fun StaggeredGlassEntrance(
    delayMillis: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(delayMillis == 0) }
    LaunchedEffect(delayMillis) {
        if (delayMillis > 0) {
            delay(delayMillis.toLong())
        }
        visible = true
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FluidEaseOut),
        label = "entranceAlpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "entranceScale"
    )
    val translationY by animateFloatAsState(
        targetValue = if (visible) 0f else 18f,
        animationSpec = tween(durationMillis = 260, easing = FluidEaseOut),
        label = "entranceOffsetY"
    )

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            this.scaleX = scale
            this.scaleY = scale
            this.translationY = translationY
        }
    ) {
        content()
    }
}
