package com.equipo.ecoquiz.features.home.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Recycling
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.equipo.ecoquiz.R
import com.equipo.ecoquiz.core.theme.CategoryAccentAll
import com.equipo.ecoquiz.core.theme.CategoryAccentEnergy
import com.equipo.ecoquiz.core.theme.CategoryAccentHabits
import com.equipo.ecoquiz.core.theme.CategoryAccentRecycling
import com.equipo.ecoquiz.core.theme.EcoGreen
import com.equipo.ecoquiz.core.theme.EcoTeal
import com.equipo.ecoquiz.core.theme.FluidEaseOut
import com.equipo.ecoquiz.core.theme.GlassCard
import com.equipo.ecoquiz.core.theme.StaggeredGlassEntrance
import com.equipo.ecoquiz.core.theme.tactilePressScale
import com.equipo.ecoquiz.features.home.EcoRank
import com.equipo.ecoquiz.features.home.QuizCategory

@Composable
fun HomeScreen(
    userName: String,
    totalXp: Int,
    gamesPlayed: Int,
    selectedCategory: QuizCategory,
    onSelectCategory: (QuizCategory) -> Unit,
    onStartGame: (categoryKey: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val rank = EcoRank.fromXp(totalXp)
    val nextRank = rank.nextRank()
    val progress = EcoRank.progressToNext(totalXp)
    val remainingXp = EcoRank.remainingXpToNext(totalXp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        StaggeredGlassEntrance(delayMillis = 0) {
            EditorialGreetingHeader(userName = userName)
        }

        StaggeredGlassEntrance(delayMillis = 45) {
            HeroGlassRankCard(
                rank = rank,
                nextRank = nextRank,
                totalXp = totalXp,
                remainingXp = remainingXp,
                progress = progress,
                gamesPlayed = gamesPlayed
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StaggeredGlassEntrance(delayMillis = 80) {
                Text(
                    text = stringResource(R.string.home_categories_title).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            val rows = QuizCategory.entries.chunked(2)
            rows.forEachIndexed { rowIndex, rowItems ->
                StaggeredGlassEntrance(delayMillis = 100 + rowIndex * 45) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { category ->
                            GlassCategoryTile(
                                category = category,
                                selected = category == selectedCategory,
                                onClick = { onSelectCategory(category) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        StaggeredGlassEntrance(delayMillis = 175) {
            PlayNowGlassButton(
                onClick = { onStartGame(selectedCategory.apiKey) }
            )
        }
    }
}

@Composable
private fun EditorialGreetingHeader(userName: String) {
    val darkTheme = isSystemInDarkTheme()
    val initial = userName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "E"
    val avatarBorder = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (darkTheme) 0.35f else 0.9f),
            Color.White.copy(alpha = 0.08f)
        )
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, avatarBorder),
            modifier = Modifier
                .size(48.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = EcoGreen.copy(alpha = 0.25f),
                    spotColor = EcoGreen.copy(alpha = 0.25f)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_greeting, userName),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HeroGlassRankCard(
    rank: EcoRank,
    nextRank: EcoRank?,
    totalXp: Int,
    remainingXp: Int,
    progress: Float,
    gamesPlayed: Int
) {
    val darkTheme = isSystemInDarkTheme()
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.04f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "xpProgressSpring"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        accentColor = MaterialTheme.colorScheme.primary,
        selected = true,
        elevation = 14.dp,
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = rank.icon(),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.profile_current_rank).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = stringResource(rank.titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.home_xp_label, totalXp),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.home_games_played, gamesPlayed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Luminous glass progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(
                    if (darkTheme) {
                        Color.White.copy(alpha = 0.10f)
                    } else {
                        Color(0xFF0E3A26).copy(alpha = 0.09f)
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(99.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (nextRank != null) {
                stringResource(
                    R.string.home_xp_to_next,
                    remainingXp,
                    stringResource(nextRank.titleRes)
                )
            } else {
                stringResource(R.string.home_max_rank_reached)
            },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GlassCategoryTile(
    category: QuizCategory,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = category.accentColor()
    val iconBgColor by animateColorAsState(
        targetValue = if (selected) accent else accent.copy(alpha = 0.14f),
        animationSpec = tween(durationMillis = 180, easing = FluidEaseOut),
        label = "categoryIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) Color.White else accent,
        animationSpec = tween(durationMillis = 180, easing = FluidEaseOut),
        label = "categoryIconTint"
    )

    GlassCard(
        modifier = modifier.heightIn(min = 136.dp),
        shape = RoundedCornerShape(22.dp),
        accentColor = accent,
        selected = selected,
        elevation = if (selected) 12.dp else 6.dp,
        contentPadding = PaddingValues(15.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon(),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(category.titleRes),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = stringResource(category.descriptionRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayNowGlassButton(
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .tactilePressScale(interactionSource, pressedScale = 0.97f)
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = EcoGreen.copy(alpha = 0.35f),
                spotColor = EcoTeal.copy(alpha = 0.35f)
            )
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
            ),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.05f)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(EcoGreen, EcoTeal)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.home_play_now),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun EcoRank.icon(): ImageVector = when (this) {
    EcoRank.SEED -> Icons.Default.Spa
    EcoRank.SPROUT -> Icons.Default.Eco
    EcoRank.GREEN_GUARDIAN -> Icons.Default.Park
    EcoRank.ECO_HERO -> Icons.Default.WorkspacePremium
}

private fun QuizCategory.icon(): ImageVector = when (this) {
    QuizCategory.ALL -> Icons.Default.Public
    QuizCategory.RECYCLING -> Icons.Default.Recycling
    QuizCategory.ENERGY -> Icons.Default.Bolt
    QuizCategory.HABITS -> Icons.Default.Eco
}

private fun QuizCategory.accentColor(): Color = when (this) {
    QuizCategory.ALL -> CategoryAccentAll
    QuizCategory.RECYCLING -> CategoryAccentRecycling
    QuizCategory.ENERGY -> CategoryAccentEnergy
    QuizCategory.HABITS -> CategoryAccentHabits
}
