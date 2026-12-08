package com.equipo.ecoquiz.features.home.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equipo.ecoquiz.R
import com.equipo.ecoquiz.core.theme.EcoIconSize
import com.equipo.ecoquiz.core.theme.ElyaAqua
import com.equipo.ecoquiz.core.theme.ElyaAquaBright
import com.equipo.ecoquiz.core.theme.ElyaCard
import com.equipo.ecoquiz.features.auth.User
import com.equipo.ecoquiz.features.home.EcoAvatar
import com.equipo.ecoquiz.features.home.EcoRank
import com.equipo.ecoquiz.features.home.QuizCategory
import com.equipo.ecoquiz.features.profile.EcoImpactCalculator
import com.equipo.ecoquiz.features.profile.GameHistoryEntry
import com.equipo.ecoquiz.features.profile.ProfileStats
import java.util.Locale

@Composable
fun ProfileScreen(
    user: User,
    totalXp: Int,
    gamesPlayed: Int,
    stats: ProfileStats = ProfileStats(),
    selectedAvatar: EcoAvatar = EcoAvatar.INITIAL,
    onSelectAvatar: (EcoAvatar) -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rank = EcoRank.fromXp(totalXp)
    val rankAccent = Color(rank.accentHex)
    val activeAvatar = if (selectedAvatar.isUnlocked(totalXp)) selectedAvatar else EcoAvatar.INITIAL
    val initial = user.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "E"
    val isGuest = user.id == "guest" || user.email.isBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = stringResource(R.string.profile_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth()
        )

        // Elya Profile Header Card
        ElyaCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            elevation = 10.dp,
            contentPadding = PaddingValues(vertical = 24.dp, horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .border(3.dp, rankAccent, CircleShape)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    rankAccent,
                                    if (rank == EcoRank.SEED) ElyaAqua else rankAccent.copy(alpha = 0.72f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when (activeAvatar) {
                        EcoAvatar.INITIAL -> Text(
                            text = initial,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                        EcoAvatar.SPROUT -> Icon(
                            imageVector = Icons.Outlined.Spa,
                            contentDescription = stringResource(activeAvatar.labelRes),
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                        EcoAvatar.SHIELD -> Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = stringResource(activeAvatar.labelRes),
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                        EcoAvatar.CROWN -> Icon(
                            imageVector = Icons.Outlined.WorkspacePremium,
                            contentDescription = stringResource(activeAvatar.labelRes),
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = user.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (user.email.isNotBlank()) {
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(
                            if (isGuest) R.string.profile_guest_badge else R.string.profile_google_badge
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Clean metrics row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProfileMetricCard(
                label = stringResource(R.string.profile_total_xp),
                value = stringResource(R.string.home_xp_label, totalXp),
                modifier = Modifier.weight(1f)
            )
            ProfileMetricCard(
                label = stringResource(R.string.profile_games_label),
                value = gamesPlayed.toString(),
                modifier = Modifier.weight(1f)
            )
        }

        // Room-backed performance & CO2 impact row
        val co2Text = stringResource(
            R.string.result_co2_value,
            String.format(Locale.US, "%.1f", stats.totalCo2SavedKg)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileCompactStatCard(
                label = stringResource(R.string.profile_best_score),
                value = "${stats.bestScore}",
                modifier = Modifier.weight(1f)
            )
            ProfileCompactStatCard(
                label = stringResource(R.string.profile_best_streak),
                value = "x${stats.bestStreak}",
                modifier = Modifier.weight(1f)
            )
            ProfileCompactStatCard(
                label = stringResource(R.string.profile_co2_saved),
                value = co2Text,
                modifier = Modifier.weight(1f)
            )
        }

        // Unlockable Eco Avatars reward showcase
        ElyaCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            elevation = 6.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.profile_avatars_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EcoAvatar.entries.forEach { avatar ->
                        val unlocked = avatar.isUnlocked(totalXp)
                        val isSelected = activeAvatar == avatar
                        val accent = Color(avatar.requiredRank.accentHex)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = unlocked) { onSelectAvatar(avatar) },
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isSelected -> accent.copy(alpha = 0.18f)
                                unlocked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (unlocked) accent.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!unlocked) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        when (avatar) {
                                            EcoAvatar.INITIAL -> Text(
                                                text = initial,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = accent
                                            )
                                            EcoAvatar.SPROUT -> Icon(
                                                imageVector = Icons.Outlined.Spa,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            EcoAvatar.SHIELD -> Icon(
                                                imageVector = Icons.Outlined.VerifiedUser,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            EcoAvatar.CROWN -> Icon(
                                                imageVector = Icons.Outlined.WorkspacePremium,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (unlocked) {
                                        stringResource(avatar.labelRes)
                                    } else {
                                        stringResource(
                                            R.string.profile_avatar_locked_xp,
                                            avatar.requiredRank.minXp
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Elya settings-style clean list card (Rank + Sign Out)
        ElyaCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            elevation = 6.dp,
            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WorkspacePremium,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(EcoIconSize.Sm)
                        )
                    }
                    Text(
                        text = stringResource(R.string.profile_current_rank),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(rank.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onSignOut)
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(EcoIconSize.Sm)
                        )
                    }
                    Text(
                        text = stringResource(R.string.profile_sign_out),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(EcoIconSize.Md)
                )
            }
        }

        // Recent match history stored locally in Room (works offline)
        ElyaCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            elevation = 6.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.profile_recent_games),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (stats.recentGames.isEmpty()) {
                    Text(
                        text = stringResource(R.string.profile_history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    stats.recentGames.take(6).forEachIndexed { idx, entry ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        HistoryEntryRow(entry = entry)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileCompactStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    ElyaCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = 5.dp,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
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

@Composable
private fun HistoryEntryRow(entry: GameHistoryEntry) {
    val roundBadge = EcoImpactCalculator.badgeForRound(entry.correctCount, entry.totalQuestions)
    val badgeColor = Color(roundBadge.accentHex)
    val categoryLabel = when {
        entry.isEndless -> stringResource(R.string.ranked_mode_title)
        else -> {
            val cat = QuizCategory.entries.firstOrNull { it.apiKey == entry.category } ?: QuizCategory.ALL
            stringResource(cat.titleRes)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = categoryLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(
                    R.string.profile_history_row_meta,
                    entry.correctCount,
                    entry.totalQuestions,
                    entry.maxStreak
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(R.string.points_short, entry.score),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(roundBadge.titleRes),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = badgeColor
            )
        }
    }
}

@Composable
private fun ProfileMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    ElyaCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        elevation = 6.dp,
        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
