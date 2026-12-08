package com.equipo.ecoquiz.features.ranking.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equipo.ecoquiz.R
import com.equipo.ecoquiz.core.theme.EcoIconSize
import com.equipo.ecoquiz.core.theme.ElyaCard
import com.equipo.ecoquiz.core.theme.ElyaPrimaryButton
import com.equipo.ecoquiz.features.home.EcoRank
import com.equipo.ecoquiz.features.ranking.RankingViewModel

private val PodiumGold = Color(0xFFEAB308)
private val PodiumSilver = Color(0xFF94A3B8)
private val PodiumBronze = Color(0xFFD97706)

@Composable
fun RankingScreen(
    viewModel: RankingViewModel,
    onBack: () -> Unit,
    showBackButton: Boolean = true
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refresh(force = false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showBackButton) {
                    ElyaCard(
                        shape = CircleShape,
                        elevation = 4.dp,
                        contentPadding = PaddingValues(12.dp),
                        onClick = onBack
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(EcoIconSize.Md)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.ranking_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            ElyaCard(
                shape = CircleShape,
                elevation = 4.dp,
                contentPadding = PaddingValues(12.dp),
                onClick = { viewModel.refresh() }
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.refresh),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(EcoIconSize.Md)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                state.hasError -> {
                    val errorMessage = state.errorResId?.let { stringResource(it) }
                        ?: state.error.orEmpty()
                    ElyaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            ElyaPrimaryButton(
                                text = stringResource(R.string.retry),
                                onClick = { viewModel.refresh() }
                            )
                        }
                    }
                }

                state.scores.isEmpty() -> {
                    ElyaCard(
                        modifier = Modifier.align(Alignment.Center),
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(24.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ranking_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(
                            top = 2.dp,
                            bottom = if (showBackButton) 24.dp else 112.dp
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(state.scores) { index, score ->
                            val isLeader = index == 0
                            val badgeTint = when (index) {
                                0 -> Color.White
                                1 -> PodiumSilver
                                2 -> PodiumBronze
                                else -> MaterialTheme.colorScheme.primary
                            }
                            ElyaCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                highlighted = isLeader,
                                elevation = if (isLeader) 10.dp else 5.dp,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isLeader) {
                                                        Color.White.copy(alpha = 0.22f)
                                                    } else if (index == 1 || index == 2) {
                                                        badgeTint.copy(alpha = 0.16f)
                                                    } else {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "#${index + 1}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isLeader) Color.White else badgeTint
                                            )
                                        }
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = score.userName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (isLeader) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                            val playerRank = EcoRank.fromXp(score.points)
                                            val rankTint = if (isLeader) Color.White else Color(playerRank.accentHex)
                                            val rankIcon = when (playerRank) {
                                                EcoRank.SEED -> Icons.Outlined.Eco
                                                EcoRank.SPROUT -> Icons.Outlined.Spa
                                                EcoRank.GREEN_GUARDIAN -> Icons.Outlined.VerifiedUser
                                                EcoRank.ECO_HERO -> Icons.Outlined.WorkspacePremium
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (isLeader) {
                                                    Color.White.copy(alpha = 0.2f)
                                                } else {
                                                    rankTint.copy(alpha = 0.14f)
                                                }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = rankIcon,
                                                        contentDescription = null,
                                                        tint = rankTint,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = stringResource(playerRank.titleRes),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = rankTint
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = stringResource(R.string.points_short, score.points),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLeader) Color.White else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
