package com.equipo.ecoquiz.features.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Filter2
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import com.equipo.ecoquiz.core.theme.EcoGreen
import com.equipo.ecoquiz.core.theme.EcoIconSize
import com.equipo.ecoquiz.core.theme.ElyaAqua
import com.equipo.ecoquiz.core.theme.ElyaAquaBright
import com.equipo.ecoquiz.core.theme.ElyaCard
import com.equipo.ecoquiz.core.theme.ElyaPrimaryButton
import com.equipo.ecoquiz.features.game.GameState
import com.equipo.ecoquiz.features.game.GameViewModel
import com.equipo.ecoquiz.features.home.EcoRank

private val StreakFireColor = Color(0xFFF97316)

@Composable
fun GameScreen(
    vm: GameViewModel,
    userName: String,
    userId: String? = null,
    soundEnabled: Boolean = true,
    onToggleSound: () -> Unit = {},
    onOpenRanking: () -> Unit,
    onFinish: (score: Int, correct: Int, total: Int, maxStreak: Int) -> Unit
) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    val soundPlayer = remember(context) { AndroidSoundEffectPlayer(context) }
    val soundDispatcher = remember(soundPlayer) { AnswerSoundDispatcher(soundPlayer) }

    DisposableEffect(soundPlayer) {
        onDispose { soundPlayer.release() }
    }

    LaunchedEffect(state.finished) {
        if (state.finished) {
            val totalAnswered = if (state.isEndless) state.answeredCount else state.questions.size
            onFinish(state.score, state.correctCount, totalAnswered, state.maxStreak)
        }
    }

    LaunchedEffect(state.isTimeUp) {
        if (state.isTimeUp) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (soundEnabled) {
                soundPlayer.playWrong()
            }
        }
    }

    LaunchedEffect(state.isAwaitingContinue, state.current) {
        if (state.isAwaitingContinue) {
            scrollState.animateScrollTo(scrollState.maxValue)
        } else {
            scrollState.animateScrollTo(0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ElyaCard(
                    shape = CircleShape,
                    elevation = 4.dp,
                    contentPadding = PaddingValues(12.dp),
                    onClick = onToggleSound
                ) {
                    Icon(
                        imageVector = if (soundEnabled) {
                            Icons.AutoMirrored.Outlined.VolumeUp
                        } else {
                            Icons.AutoMirrored.Outlined.VolumeOff
                        },
                        contentDescription = stringResource(
                            if (soundEnabled) R.string.sound_mute else R.string.sound_unmute
                        ),
                        tint = if (soundEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(EcoIconSize.Md)
                    )
                }
                ElyaCard(
                    shape = CircleShape,
                    elevation = 4.dp,
                    contentPadding = PaddingValues(12.dp),
                    onClick = onOpenRanking
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEvents,
                        contentDescription = stringResource(R.string.ranking_title),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(EcoIconSize.Md)
                    )
                }
            }
        }

        if (state.isLoading || state.questions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return
        }

        val question = state.questions[state.current]
        val progress = (state.current + 1).toFloat() / state.questions.size.toFloat()
        val timerFraction by animateFloatAsState(
            targetValue = (state.timeLeftSeconds.toFloat() / GameState.QUESTION_TIME_SECONDS.toFloat())
                .coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 300),
            label = "timerFraction"
        )
        val isLowTime = state.timeLeftSeconds <= 5
        val timerColor = if (isLowTime) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isOffline) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.offline_mode_banner),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.isEndless) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.endless_question_number,
                                if (state.isAwaitingContinue) state.answeredCount else state.answeredCount + 1
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(state.maxLives) { lifeIndex ->
                                val alive = lifeIndex < state.lives
                                Icon(
                                    imageVector = if (alive) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (lifeIndex == 0) {
                                        stringResource(R.string.endless_lives_cd, state.lives, state.maxLives)
                                    } else null,
                                    tint = if (alive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(
                            R.string.question_progress,
                            state.current + 1,
                            state.questions.size
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(visible = state.currentStreak >= 2) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = StreakFireColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, StreakFireColor.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = StreakFireColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.game_streak_badge, state.currentStreak),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = StreakFireColor
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = timerColor.copy(alpha = if (isLowTime) 0.16f else 0.12f),
                        border = if (isLowTime) BorderStroke(1.dp, timerColor.copy(alpha = 0.5f)) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = timerColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.game_timer_seconds, state.timeLeftSeconds),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = timerColor
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.score, state.score),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 15-second countdown bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(timerFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            if (isLowTime) {
                                Brush.horizontalGradient(
                                    listOf(MaterialTheme.colorScheme.error, StreakFireColor)
                                )
                            } else {
                                Brush.horizontalGradient(listOf(ElyaAquaBright, ElyaAqua))
                            }
                        )
                )
            }

            if (state.isEndless) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LifelineButton(
                        label = stringResource(R.string.lifeline_fifty_fifty),
                        unlocked = state.fiftyFiftyUnlocked,
                        used = state.fiftyFiftyUsed,
                        enabled = state.canActivateFiftyFifty,
                        requiredRankLabel = stringResource(EcoRank.SPROUT.titleRes),
                        accent = Color(EcoRank.SPROUT.accentHex),
                        icon = Icons.Outlined.Filter2,
                        onClick = { vm.useFiftyFifty() },
                        modifier = Modifier.weight(1f)
                    )
                    LifelineButton(
                        label = stringResource(R.string.lifeline_skip),
                        unlocked = state.skipUnlocked,
                        used = state.skipUsed,
                        enabled = state.canActivateSkip,
                        requiredRankLabel = stringResource(EcoRank.GREEN_GUARDIAN.titleRes),
                        accent = Color(EcoRank.GREEN_GUARDIAN.accentHex),
                        icon = Icons.Outlined.SkipNext,
                        onClick = { vm.useSkip() },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                // Subtle classic quiz progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    )
                }
            }

            ElyaCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevation = 10.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Text(
                    text = question.text,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            question.options.forEachIndexed { index, optionText ->
                val revealed = state.isAwaitingContinue
                val selected = state.selectedOption
                val eliminated = index in state.eliminatedOptionIndices
                val containerColor = when {
                    !revealed -> MaterialTheme.colorScheme.surface
                    index == question.correctIndex -> EcoGreen
                    index == selected -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val contentColor = when {
                    !revealed -> MaterialTheme.colorScheme.onSurface
                    index == question.correctIndex || index == selected -> Color.White
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val border = if (!revealed && !eliminated) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                } else {
                    null
                }

                Button(
                    onClick = {
                        val isCorrect = index == question.correctIndex
                        haptics.performHapticFeedback(
                            if (isCorrect) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress
                        )
                        soundDispatcher.onOptionSelected(
                            selectedIndex = index,
                            correctIndex = question.correctIndex,
                            alreadyAnswered = revealed,
                            eliminatedIndices = state.eliminatedOptionIndices,
                            soundEnabled = soundEnabled
                        )
                        vm.answer(index, userName, userId)
                    },
                    enabled = !revealed && !eliminated,
                    shape = RoundedCornerShape(16.dp),
                    border = border,
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 3.dp,
                        pressedElevation = 1.dp,
                        disabledElevation = 0.dp
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = containerColor,
                        contentColor = contentColor,
                        disabledContainerColor = containerColor,
                        disabledContentColor = contentColor
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .alpha(if (eliminated && !revealed) 0.28f else 1f)
                ) {
                    Text(
                        text = optionText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            AnimatedVisibility(
                visible = state.isAwaitingContinue,
                enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                exit = fadeOut(tween(140))
            ) {
                val answeredCorrectly = state.selectedOption == question.correctIndex && !state.isTimeUp
                val feedbackAccent = if (answeredCorrectly) EcoGreen else MaterialTheme.colorScheme.error
                val feedbackHeadline = when {
                    answeredCorrectly -> stringResource(R.string.game_feedback_correct, state.lastPointsEarned)
                    state.isTimeUp -> stringResource(R.string.game_feedback_time_up)
                    else -> stringResource(R.string.game_feedback_wrong)
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = feedbackAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.2.dp, feedbackAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = feedbackHeadline,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = feedbackAccent
                            )
                            if (question.explanation.isNotBlank()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lightbulb,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(18.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stringResource(R.string.game_did_you_know),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = question.explanation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ElyaPrimaryButton(
                        text = stringResource(
                            if (state.isLastStep) R.string.game_see_results else R.string.game_continue
                        ),
                        onClick = { vm.nextQuestion(userName, userId) },
                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward
                    )
                }
            }
        }
    }
}

@Composable
private fun LifelineButton(
    label: String,
    unlocked: Boolean,
    used: Boolean,
    enabled: Boolean,
    requiredRankLabel: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStyle = unlocked && !used
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (activeStyle) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (activeStyle) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (unlocked) icon else Icons.Outlined.Lock,
                contentDescription = null,
                tint = if (activeStyle) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = when {
                    !unlocked -> "$label · $requiredRankLabel"
                    used -> "$label · ${stringResource(R.string.lifeline_used)}"
                    else -> label
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (activeStyle) FontWeight.SemiBold else FontWeight.Normal,
                color = if (activeStyle) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
