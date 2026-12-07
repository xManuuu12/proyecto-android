package com.equipo.ecoquiz

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.equipo.ecoquiz.core.di.AppContainer
import com.equipo.ecoquiz.core.theme.EcoQuizTheme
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

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BottomNavDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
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
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = stringResource(destination.labelRes)
                                )
                            },
                            label = { Text(stringResource(destination.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "login",
            modifier = if (showBottomBar) Modifier.padding(innerPadding) else Modifier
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
    }
}
