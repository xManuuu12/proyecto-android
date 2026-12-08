package com.equipo.ecoquiz.features.game.ui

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
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Filter2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SkipNext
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
import androidx.compose.ui.platform.LocalContext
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
import com.equipo.ecoquiz.features.game.GameViewModel
import com.equipo.ecoquiz.features.home.EcoRank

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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                state.answeredCount + 1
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
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.score, state.score),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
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
                // Clean Elya aqua progress track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp))
                            .background(Brush.horizontalGradient(listOf(ElyaAquaBright, ElyaAqua)))
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            ElyaCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevation = 10.dp,
                contentPadding = PaddingValues(22.dp)
            ) {
                Text(
                    text = question.text,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            question.options.forEachIndexed { index, optionText ->
                val selected = state.selectedOption
                val eliminated = index in state.eliminatedOptionIndices
                val containerColor = when {
                    selected == null -> MaterialTheme.colorScheme.surface
                    index == question.correctIndex -> EcoGreen
                    index == selected -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val contentColor = when {
                    selected == null -> MaterialTheme.colorScheme.onSurface
                    index == question.correctIndex || index == selected -> Color.White
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val border = if (selected == null && !eliminated) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                } else {
                    null
                }

                Button(
                    onClick = {
                        soundDispatcher.onOptionSelected(
                            selectedIndex = index,
                            correctIndex = question.correctIndex,
                            alreadyAnswered = selected != null,
                            eliminatedIndices = state.eliminatedOptionIndices,
                            soundEnabled = soundEnabled
                        )
                        vm.answer(index, userName, userId)
                    },
                    enabled = selected == null && !eliminated,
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
                        .alpha(if (eliminated && selected == null) 0.28f else 1f)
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
