package com.equipo.ecoquiz.features.game.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equipo.ecoquiz.R
import com.equipo.ecoquiz.core.audio.AndroidSoundEffectPlayer
import com.equipo.ecoquiz.core.audio.AnswerSoundDispatcher
import com.equipo.ecoquiz.core.theme.ElyaAqua
import com.equipo.ecoquiz.core.theme.ElyaAquaBright
import com.equipo.ecoquiz.core.theme.ElyaCard
import com.equipo.ecoquiz.core.theme.ElyaPrimaryButton
import com.equipo.ecoquiz.features.home.EcoRank
import com.equipo.ecoquiz.features.profile.EcoImpactCalculator
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ResultScreen(
    userName: String,
    score: Int,
    correct: Int,
    total: Int,
    maxStreak: Int = 0,
    isEndless: Boolean = false,
    leveledUpRank: EcoRank? = null,
    soundEnabled: Boolean = true,
    onPlayAgain: () -> Unit,
    onViewRanking: () -> Unit,
    onBackToHome: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var showLevelUpOverlay by remember(leveledUpRank) { mutableStateOf(leveledUpRank != null) }
    val accuracyPct = EcoImpactCalculator.accuracyPercent(correct, total)
    val roundBadge = EcoImpactCalculator.badgeForRound(correct, total)
    val roundBadgeAccent = Color(roundBadge.accentHex)
    val co2Formatted = String.format(Locale.US, "%.1f", EcoImpactCalculator.co2SavedKg(correct))
    val roundBadgeTitle = stringResource(roundBadge.titleRes)
    val shareMessage = stringResource(
        R.string.result_share_message,
        score,
        correct,
        total,
        maxStreak,
        co2Formatted,
        roundBadgeTitle
    )
    val shareChooserTitle = stringResource(R.string.result_share_chooser)

    if (leveledUpRank != null) {
        val soundPlayer = remember(context) { AndroidSoundEffectPlayer(context) }
        val dispatcher = remember(soundPlayer) { AnswerSoundDispatcher(soundPlayer) }

        DisposableEffect(soundPlayer) {
            onDispose { soundPlayer.release() }
        }

        LaunchedEffect(leveledUpRank, soundEnabled) {
            dispatcher.onLevelUp(leveledUp = true, soundEnabled = soundEnabled)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ElyaCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = 12.dp,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ElyaAquaBright, ElyaAqua))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EmojiEvents,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(42.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.result_title, userName),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Dynamic round eco badge
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = roundBadgeAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, roundBadgeAccent.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = rankIcon(roundBadge),
                                contentDescription = null,
                                tint = roundBadgeAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$roundBadgeTitle · ${stringResource(R.string.result_badge_label, accuracyPct)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = roundBadgeAccent
                            )
                        }
                    }

                    if (leveledUpRank != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val rankAccent = Color(leveledUpRank.accentHex)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = rankAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, rankAccent.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = rankIcon(leveledUpRank),
                                    contentDescription = null,
                                    tint = rankAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${stringResource(R.string.level_up_title)} · ${stringResource(leveledUpRank.titleRes)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = rankAccent
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.score, score),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (isEndless) {
                            stringResource(R.string.result_endless_summary, correct)
                        } else {
                            stringResource(R.string.result_summary, correct, total)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Eco impact + streak summary strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResultStatPill(
                            label = stringResource(R.string.result_max_streak_label),
                            value = "x$maxStreak",
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatPill(
                            label = stringResource(R.string.result_co2_label),
                            value = stringResource(R.string.result_co2_value, co2Formatted),
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatPill(
                            label = stringResource(R.string.result_accuracy_label),
                            value = "$accuracyPct%",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    ElyaPrimaryButton(
                        text = stringResource(R.string.view_ranking),
                        onClick = onViewRanking
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareMessage)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, shareChooserTitle))
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.result_share_button).uppercase(),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onPlayAgain,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.play_again).uppercase(),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (onBackToHome != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = onBackToHome,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.back_to_home),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showLevelUpOverlay && leveledUpRank != null,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            ),
            exit = fadeOut(tween(180))
        ) {
            if (leveledUpRank != null) {
                LevelUpCelebrationOverlay(
                    rank = leveledUpRank,
                    onDismiss = { showLevelUpOverlay = false }
                )
            }
        }
    }
}

@Composable
private fun LevelUpCelebrationOverlay(
    rank: EcoRank,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val badgeScale = remember { Animatable(0.35f) }
    val burstProgress = remember { Animatable(0f) }
    val rankAccent = Color(rank.accentHex)

    LaunchedEffect(rank) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    LaunchedEffect(rank) {
        burstProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        ElyaCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(26.dp),
            elevation = 16.dp,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(152.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = size.minDimension / 2f
                        val p = burstProgress.value
                        val alpha = (1f - p * 0.85f).coerceIn(0f, 1f)

                        // Expanding celebration ring
                        drawCircle(
                            color = rankAccent.copy(alpha = alpha * 0.35f),
                            radius = maxRadius * (0.45f + 0.52f * p),
                            center = center
                        )

                        // Eco confetti particles
                        val particleColors = listOf(
                            rankAccent,
                            ElyaAquaBright,
                            Color(0xFF22C55E),
                            Color(0xFFFACC15)
                        )
                        val count = 12
                        for (i in 0 until count) {
                            val angle = (2.0 * PI / count) * i
                            val distance = maxRadius * (0.42f + 0.56f * p)
                            val x = center.x + (cos(angle) * distance).toFloat()
                            val y = center.y + (sin(angle) * distance).toFloat()
                            val radius = if (i % 2 == 0) 6.dp.toPx() else 4.dp.toPx()
                            drawCircle(
                                color = particleColors[i % particleColors.size].copy(alpha = alpha),
                                radius = radius * (1f - 0.35f * p),
                                center = Offset(x, y)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .scale(badgeScale.value)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(rankAccent, rankAccent.copy(alpha = 0.72f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = rankIcon(rank),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.level_up_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = rankAccent,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.level_up_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(rank.titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = rankAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, rankAccent.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.level_up_unlocked_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = rankAccent
                        )
                        Text(
                            text = stringResource(rank.rewardRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                ElyaPrimaryButton(
                    text = stringResource(R.string.level_up_continue),
                    onClick = onDismiss
                )
            }
        }
    }
}

private fun rankIcon(rank: EcoRank): ImageVector = when (rank) {
    EcoRank.SEED -> Icons.Outlined.Eco
    EcoRank.SPROUT -> Icons.Outlined.Spa
    EcoRank.GREEN_GUARDIAN -> Icons.Outlined.VerifiedUser
    EcoRank.ECO_HERO -> Icons.Outlined.WorkspacePremium
}

@Composable
private fun ResultStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
