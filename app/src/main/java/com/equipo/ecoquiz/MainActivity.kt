package com.equipo.ecoquiz

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.equipo.ecoquiz.core.di.AppContainer
import com.equipo.ecoquiz.core.theme.EcoGlassBackground
import com.equipo.ecoquiz.core.theme.EcoQuizTheme
import com.equipo.ecoquiz.core.theme.FluidEaseOut
import com.equipo.ecoquiz.core.theme.tactilePressScale
import com.equipo.ecoquiz.features.auth.AuthViewModel
import com.equipo.ecoquiz.features.auth.User
import com.equipo.ecoquiz.features.auth.ui.LoginScreen
import com.equipo.ecoquiz.features.game.GameViewModel
import com.equipo.ecoquiz.features.game.ui.GameScreen
import com.equipo.ecoquiz.features.game.ui.ResultScreen
import com.equipo.ecoquiz.features.home.QuizCategory
import com.equipo.ecoquiz.features.home.ui.HomeScreen
import com.equipo.ecoquiz.features.home.ui.ProfileScreen
import com.equipo.ecoquiz.features.ranking.RankingViewModel
import com.equipo.ecoquiz.features.ranking.ui.RankingScreen

private enum class BottomNavDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Default.Home),
    RANKING("ranking", R.string.nav_ranking, Icons.Default.EmojiEvents),
    PROFILE("profile", R.string.nav_profile, Icons.Default.Person)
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

private fun buildGameRoute(userName: String, category: String?): String {
    val encodedUser = Uri.encode(userName)
    return if (category.isNullOrBlank()) {
        "game/$encodedUser"
    } else {
        "game/$encodedUser?category=${Uri.encode(category)}"
    }
}

private fun buildResultRoute(
    userName: String,
    score: Int,
    correct: Int,
    total: Int,
    category: String?
): String {
    val encodedUser = Uri.encode(userName)
    val base = "result/$encodedUser/$score/$correct/$total"
    return if (category.isNullOrBlank()) {
        base
    } else {
        "$base?category=${Uri.encode(category)}"
    }
}

@Composable
private fun EcoQuizNavGraph(container: AppContainer) {
    val navController = rememberNavController()
    var currentUser by remember { mutableStateOf<User?>(null) }
    var totalXp by remember { mutableIntStateOf(0) }
    var gamesPlayed by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(QuizCategory.ALL) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val bottomBarRoutes = remember { BottomNavDestination.entries.map { it.route }.toSet() }
    val showBottomBar = currentRoute in bottomBarRoutes

    EcoGlassBackground {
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
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    onStartGame = { categoryKey ->
                        navController.navigate(buildGameRoute(user.name, categoryKey))
                    }
                )
            }

            composable(
                route = "game/{userName}?category={category}",
                arguments = listOf(
                    navArgument("userName") { type = NavType.StringType },
                    navArgument("category") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStack ->
                val userName = Uri.decode(backStack.arguments?.getString("userName").orEmpty())
                val category = backStack.arguments?.getString("category")?.takeIf { it.isNotBlank() }
                val gameVm: GameViewModel = viewModel(
                    factory = GameViewModel.factory(container.gameRepository, category)
                )
                GameScreen(
                    vm = gameVm,
                    userName = userName,
                    onOpenRanking = {
                        navController.navigate(BottomNavDestination.RANKING.route) {
                            launchSingleTop = true
                        }
                    },
                    onFinish = { score, correct, total ->
                        totalXp += score
                        gamesPlayed += 1
                        navController.navigate(
                            buildResultRoute(userName, score, correct, total, category)
                        ) {
                            popUpTo("game/{userName}?category={category}") { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = "result/{userName}/{score}/{correct}/{total}?category={category}",
                arguments = listOf(
                    navArgument("userName") { type = NavType.StringType },
                    navArgument("score") { type = NavType.IntType },
                    navArgument("correct") { type = NavType.IntType },
                    navArgument("total") { type = NavType.IntType },
                    navArgument("category") {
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
                val category = backStack.arguments?.getString("category")?.takeIf { it.isNotBlank() }
                ResultScreen(
                    userName = userName,
                    score = score,
                    correct = correct,
                    total = total,
                    onPlayAgain = {
                        navController.navigate(buildGameRoute(userName, category)) {
                            popUpTo("result/{userName}/{score}/{correct}/{total}?category={category}") {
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
                RankingScreen(
                    viewModel = rankingVm,
                    onBack = { navController.popBackStack() },
                    showBackButton = false
                )
            }

            composable(BottomNavDestination.PROFILE.route) {
                val user = currentUser ?: User(id = "guest", name = "EcoQuiz")
                ProfileScreen(
                    user = user,
                    totalXp = totalXp,
                    gamesPlayed = gamesPlayed,
                    onSignOut = {
                        currentUser = null
                        totalXp = 0
                        gamesPlayed = 0
                        selectedCategory = QuizCategory.ALL
                        navController.navigate("login") {
                            popUpTo(BottomNavDestination.HOME.route) { inclusive = true }
                        }
                    }
                )
            }
        }

        if (showBottomBar) {
            FloatingGlassNavBar(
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
 * Floating translucent glass dock inspired by apple-design (translucent chrome with
 * bright top specular border, soft scroll-edge fade underneath, and tactile 0.97 press feedback).
 */
@Composable
private fun FloatingGlassNavBar(
    currentRoute: String?,
    onSelect: (BottomNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val darkTheme = isSystemInDarkTheme()
    val haptics = LocalHapticFeedback.current
    val dockShape = RoundedCornerShape(30.dp)

    val edgeFadeColor = if (darkTheme) Color(0xFF07140E) else Color(0xFFE6F2EC)
    val dockFill = if (darkTheme) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF172D23).copy(alpha = 0.88f),
                Color(0xFF0C1B14).copy(alpha = 0.92f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.88f),
                Color(0xFFF1F8F4).copy(alpha = 0.82f)
            )
        )
    }
    val dockBorder = if (darkTheme) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.35f))
        )
    }
    val shadowColor = if (darkTheme) {
        Color.Black.copy(alpha = 0.55f)
    } else {
        Color(0xFF0A3220).copy(alpha = 0.16f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        edgeFadeColor.copy(alpha = 0.85f)
                    )
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = dockShape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor
                ),
            shape = dockShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, dockBorder)
        ) {
            Row(
                modifier = Modifier
                    .background(dockFill)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavDestination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    val interactionSource = remember { MutableInteractionSource() }
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = if (darkTheme) 0.24f else 0.15f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(durationMillis = 180, easing = FluidEaseOut),
                        label = "navPillColor"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 180, easing = FluidEaseOut),
                        label = "navContentColor"
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .tactilePressScale(interactionSource, pressedScale = 0.96f)
                            .clip(RoundedCornerShape(22.dp))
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
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(destination.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
