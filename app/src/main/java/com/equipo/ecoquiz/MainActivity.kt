package com.equipo.ecoquiz

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.equipo.ecoquiz.core.audio.SoundSettingsStore
import com.equipo.ecoquiz.core.di.AppContainer
import com.equipo.ecoquiz.core.theme.EcoIconSize
import com.equipo.ecoquiz.core.theme.EcoQuizTheme
import com.equipo.ecoquiz.core.theme.ElyaAqua
import com.equipo.ecoquiz.core.theme.ElyaAquaBright
import com.equipo.ecoquiz.core.theme.ElyaCanvas
import com.equipo.ecoquiz.core.theme.ElyaEaseOut
import com.equipo.ecoquiz.core.theme.tactilePressScale
import com.equipo.ecoquiz.features.auth.AuthViewModel
import com.equipo.ecoquiz.features.auth.User
import com.equipo.ecoquiz.features.auth.ui.LoginScreen
import com.equipo.ecoquiz.features.game.GameMode
import com.equipo.ecoquiz.features.game.GameViewModel
import com.equipo.ecoquiz.features.game.ui.GameScreen
import com.equipo.ecoquiz.features.game.ui.ResultScreen
import com.equipo.ecoquiz.features.home.DailyStreakStore
import com.equipo.ecoquiz.features.home.EcoAvatar
import com.equipo.ecoquiz.features.home.EcoRank
import com.equipo.ecoquiz.features.home.PlayerProgress
import com.equipo.ecoquiz.features.home.PlayerProgressMerger
import com.equipo.ecoquiz.features.home.PlayerProgressStore
import com.equipo.ecoquiz.features.home.QuizCategory
import com.equipo.ecoquiz.features.home.ui.HomeScreen
import com.equipo.ecoquiz.features.home.ui.ProfileScreen
import com.equipo.ecoquiz.features.profile.GameHistoryEntry
import com.equipo.ecoquiz.features.profile.ProfileStats
import com.equipo.ecoquiz.features.ranking.RankingViewModel
import com.equipo.ecoquiz.features.ranking.ui.RankingScreen
import kotlinx.coroutines.launch

private enum class BottomNavDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Outlined.Home),
    RANKING("ranking", R.string.nav_ranking, Icons.Outlined.EmojiEvents),
    PROFILE("profile", R.string.nav_profile, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as EcoQuizApp).container
        setContent {
            EcoQuizTheme {
                EcoQuizNavGraph(container = container)
            }
        }
    }
}

private fun buildGameRoute(
    userName: String,
    category: String?,
    mode: GameMode = GameMode.CLASSIC
): String {
    val encodedUser = Uri.encode(userName)
    val params = buildList {
        if (!category.isNullOrBlank()) add("category=${Uri.encode(category)}")
        if (mode != GameMode.CLASSIC) add("mode=${mode.name}")
    }
    return if (params.isEmpty()) "game/$encodedUser" else "game/$encodedUser?${params.joinToString("&")}"
}

private fun buildResultRoute(
    userName: String,
    score: Int,
    correct: Int,
    total: Int,
    maxStreak: Int,
    category: String?,
    mode: GameMode = GameMode.CLASSIC,
    leveledUpRank: EcoRank? = null
): String {
    val encodedUser = Uri.encode(userName)
    val base = "result/$encodedUser/$score/$correct/$total/$maxStreak"
    val params = buildList {
        if (!category.isNullOrBlank()) add("category=${Uri.encode(category)}")
        if (mode != GameMode.CLASSIC) add("mode=${mode.name}")
        if (leveledUpRank != null) add("leveledUp=${leveledUpRank.name}")
    }
    return if (params.isEmpty()) base else "$base?${params.joinToString("&")}"
}

@Composable
private fun EcoQuizNavGraph(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val streakStore = remember(context) { DailyStreakStore(context) }
    val soundSettingsStore = remember(context) { SoundSettingsStore(context) }
    val progressStore = remember(context) { PlayerProgressStore(context) }
    val navController = rememberNavController()
    var currentUser by remember { mutableStateOf<User?>(null) }
    var totalXp by remember { mutableIntStateOf(0) }
    var gamesPlayed by remember { mutableIntStateOf(0) }
    var dailyStreak by remember { mutableIntStateOf(0) }
    var soundEnabled by remember { mutableStateOf(soundSettingsStore.isSoundEnabled()) }
    var selectedCategory by remember { mutableStateOf(QuizCategory.ALL) }
    var selectedAvatar by remember { mutableStateOf(EcoAvatar.INITIAL) }

    fun resolveAccountId(user: User?, fallbackName: String): String {
        return user?.let { u ->
            if (u.id == "guest" || u.id.isBlank()) {
                "guest:${fallbackName.trim().lowercase()}"
            } else {
                u.id
            }
        } ?: "guest:${fallbackName.trim().lowercase()}"
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val bottomBarRoutes = remember { BottomNavDestination.entries.map { it.route }.toSet() }
    val showBottomBar = currentRoute in bottomBarRoutes

    ElyaCanvas {
        NavHost(
            navController = navController,
            startDestination = "login",
            modifier = Modifier.fillMaxSize()
        ) {
            composable("login") {
                val authVm: AuthViewModel = viewModel(
                    factory = AuthViewModel.factory(container.authRepository)
                )
                LoginScreen(
                    viewModel = authVm,
                    onAuthenticated = { user ->
                        currentUser = user
                        val accountId = resolveAccountId(user, user.name)
                        val localProgress = progressStore.load(accountId)
                        totalXp = localProgress.totalXp
                        gamesPlayed = localProgress.gamesPlayed
                        selectedAvatar = localProgress.selectedAvatar
                        dailyStreak = streakStore.getCurrentStreak(accountId)

                        scope.launch {
                            val remote = container.gameRepository.fetchPlayerProgress(accountId)
                            val stillSameUser = currentUser?.let { resolveAccountId(it, it.name) } == accountId
                            if (remote != null && stillSameUser) {
                                val merged = PlayerProgressMerger.merge(
                                    local = progressStore.load(accountId),
                                    remoteXp = remote.totalXp,
                                    remoteGamesPlayed = remote.gamesPlayed
                                )
                                progressStore.save(accountId, merged)
                                totalXp = merged.totalXp
                                gamesPlayed = merged.gamesPlayed
                                selectedAvatar = merged.selectedAvatar
                            }
                        }

                        navController.navigate(BottomNavDestination.HOME.route) {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                )
            }

            composable(BottomNavDestination.HOME.route) {
                val user = currentUser ?: User(id = "guest", name = "EcoQuiz")
                HomeScreen(
                    userName = user.name,
                    totalXp = totalXp,
                    gamesPlayed = gamesPlayed,
                    dailyStreak = dailyStreak,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    onStartGame = { categoryKey ->
                        navController.navigate(buildGameRoute(user.name, categoryKey, GameMode.CLASSIC))
                    },
                    onStartRankedEndless = {
                        navController.navigate(buildGameRoute(user.name, null, GameMode.RANKED_ENDLESS))
                    }
                )
            }

            composable(
                route = "game/{userName}?category={category}&mode={mode}",
                arguments = listOf(
                    navArgument("userName") { type = NavType.StringType },
                    navArgument("category") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("mode") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = GameMode.CLASSIC.name
                    }
                )
            ) { backStack ->
                val userName = Uri.decode(backStack.arguments?.getString("userName").orEmpty())
                val category = backStack.arguments?.getString("category")?.takeIf { it.isNotBlank() }
                val mode = GameMode.fromNameOrDefault(backStack.arguments?.getString("mode"))
                val gameVm: GameViewModel = viewModel(
                    factory = GameViewModel.factory(
                        repo = container.gameRepository,
                        category = category,
                        mode = mode,
                        playerXp = totalXp,
                        seenTracker = container.seenQuestionsTracker
                    )
                )
                val accountId = resolveAccountId(currentUser, userName)
                GameScreen(
                    vm = gameVm,
                    userName = userName,
                    userId = accountId,
                    soundEnabled = soundEnabled,
                    onToggleSound = {
                        val next = !soundEnabled
                        soundEnabled = next
                        soundSettingsStore.setSoundEnabled(next)
                    },
                    onOpenRanking = {
                        navController.navigate(BottomNavDestination.RANKING.route) {
                            launchSingleTop = true
                        }
                    },
                    onFinish = { score, correct, total, maxStreak ->
                        val previousXp = totalXp
                        val updatedXp = totalXp + score
                        val updatedGames = gamesPlayed + 1
                        totalXp = updatedXp
                        gamesPlayed = updatedGames
                        dailyStreak = streakStore.recordGamePlayed(accountId)
                        progressStore.save(
                            accountId,
                            PlayerProgress(
                                totalXp = updatedXp,
                                gamesPlayed = updatedGames,
                                selectedAvatar = selectedAvatar
                            )
                        )
                        scope.launch {
                            container.profileRepository.recordGame(
                                GameHistoryEntry(
                                    accountId = accountId,
                                    userName = userName,
                                    score = score,
                                    correctCount = correct,
                                    totalQuestions = total,
                                    maxStreak = maxStreak,
                                    category = category,
                                    isEndless = mode == GameMode.RANKED_ENDLESS
                                )
                            )
                            container.gameRepository.syncPlayerProgress(
                                userId = accountId,
                                userName = userName,
                                totalXp = updatedXp,
                                gamesPlayed = updatedGames
                            )
                        }
                        val leveledUp = EcoRank.detectLevelUp(previousXp, updatedXp)
                        navController.navigate(
                            buildResultRoute(userName, score, correct, total, maxStreak, category, mode, leveledUp)
                        ) {
                            popUpTo("game/{userName}?category={category}&mode={mode}") { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = "result/{userName}/{score}/{correct}/{total}/{maxStreak}?category={category}&mode={mode}&leveledUp={leveledUp}",
                arguments = listOf(
                    navArgument("userName") { type = NavType.StringType },
                    navArgument("score") { type = NavType.IntType },
                    navArgument("correct") { type = NavType.IntType },
                    navArgument("total") { type = NavType.IntType },
                    navArgument("maxStreak") { type = NavType.IntType },
                    navArgument("category") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("mode") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = GameMode.CLASSIC.name
                    },
                    navArgument("leveledUp") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStack ->
                val userName = Uri.decode(backStack.arguments?.getString("userName").orEmpty())
                val score = backStack.arguments?.getInt("score") ?: 0
                val correct = backStack.arguments?.getInt("correct") ?: 0
                val total = backStack.arguments?.getInt("total") ?: 10
                val maxStreak = backStack.arguments?.getInt("maxStreak") ?: 0
                val category = backStack.arguments?.getString("category")?.takeIf { it.isNotBlank() }
                val mode = GameMode.fromNameOrDefault(backStack.arguments?.getString("mode"))
                val leveledUpRank = EcoRank.fromNameOrNull(backStack.arguments?.getString("leveledUp"))
                ResultScreen(
                    userName = userName,
                    score = score,
                    correct = correct,
                    total = total,
                    maxStreak = maxStreak,
                    isEndless = mode == GameMode.RANKED_ENDLESS,
                    leveledUpRank = leveledUpRank,
                    soundEnabled = soundEnabled,
                    onPlayAgain = {
                        navController.navigate(buildGameRoute(userName, category, mode)) {
                            popUpTo("result/{userName}/{score}/{correct}/{total}/{maxStreak}?category={category}&mode={mode}&leveledUp={leveledUp}") {
                                inclusive = true
                            }
                        }
                    },
                    onViewRanking = {
                        navController.navigate(BottomNavDestination.RANKING.route) {
                            popUpTo(BottomNavDestination.HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onBackToHome = {
                        navController.navigate(BottomNavDestination.HOME.route) {
                            popUpTo(BottomNavDestination.HOME.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(BottomNavDestination.RANKING.route) {
                val rankingVm: RankingViewModel = viewModel(
                    factory = RankingViewModel.factory(container.rankingRepository)
                )
                val activeAccountId = currentUser?.let { resolveAccountId(it, it.name) }
                RankingScreen(
                    viewModel = rankingVm,
                    onBack = { navController.popBackStack() },
                    showBackButton = false,
                    currentUserId = activeAccountId,
                    currentUserName = currentUser?.name,
                    currentUserXp = totalXp
                )
            }

            composable(BottomNavDestination.PROFILE.route) {
                val user = currentUser ?: User(id = "guest", name = "EcoQuiz")
                val accountId = resolveAccountId(currentUser, user.name)
                val profileStats by container.profileRepository
                    .observeStats(accountId)
                    .collectAsState(initial = ProfileStats())
                ProfileScreen(
                    user = user,
                    totalXp = totalXp,
                    gamesPlayed = gamesPlayed,
                    stats = profileStats,
                    selectedAvatar = selectedAvatar,
                    onSelectAvatar = { avatar ->
                        selectedAvatar = avatar
                        progressStore.save(
                            accountId,
                            PlayerProgress(
                                totalXp = totalXp,
                                gamesPlayed = gamesPlayed,
                                selectedAvatar = avatar
                            )
                        )
                    },
                    onSignOut = {
                        currentUser = null
                        totalXp = 0
                        gamesPlayed = 0
                        dailyStreak = 0
                        selectedCategory = QuizCategory.ALL
                        selectedAvatar = EcoAvatar.INITIAL
                        navController.navigate("login") {
                            popUpTo(BottomNavDestination.HOME.route) { inclusive = true }
                        }
                    }
                )
            }
        }

        if (showBottomBar) {
            ElyaBottomNavBar(
                currentRoute = currentRoute,
                onSelect = { destination ->
                    if (currentRoute != destination.route) {
                        navController.navigate(destination.route) {
                            popUpTo(BottomNavDestination.HOME.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

/**
 * Elya UI Kit signature vibrant aqua-teal rounded bottom bar with crisp white icons
 * and translucent white active pill indicator (>=48dp touch targets).
 */
@Composable
private fun ElyaBottomNavBar(
    currentRoute: String?,
    onSelect: (BottomNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val barShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = barShape,
                ambientColor = ElyaAqua.copy(alpha = 0.35f),
                spotColor = ElyaAqua.copy(alpha = 0.35f)
            ),
        shape = barShape,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(ElyaAquaBright, ElyaAqua)))
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavDestination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    val interactionSource = remember { MutableInteractionSource() }
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            Color.White.copy(alpha = 0.22f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(durationMillis = 160, easing = ElyaEaseOut),
                        label = "elyaNavPill"
                    )
                    val contentTint = if (selected) Color.White else Color.White.copy(alpha = 0.78f)

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tactilePressScale(interactionSource, pressedScale = 0.96f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(pillColor)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(destination)
                                }
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = stringResource(destination.labelRes),
                            tint = contentTint,
                            modifier = Modifier.size(EcoIconSize.Md)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(destination.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = contentTint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
