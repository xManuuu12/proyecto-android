package com.equipo.ecoquiz

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.equipo.ecoquiz.core.di.AppContainer
import com.equipo.ecoquiz.core.theme.EcoQuizTheme
import com.equipo.ecoquiz.features.auth.AuthViewModel
import com.equipo.ecoquiz.features.auth.ui.LoginScreen
import com.equipo.ecoquiz.features.game.GameViewModel
import com.equipo.ecoquiz.features.game.ui.GameScreen
import com.equipo.ecoquiz.features.game.ui.ResultScreen
import com.equipo.ecoquiz.features.ranking.RankingViewModel
import com.equipo.ecoquiz.features.ranking.ui.RankingScreen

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

@Composable
private fun EcoQuizNavGraph(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            val authVm: AuthViewModel = viewModel(
                factory = AuthViewModel.factory(container.authRepository)
            )
            LoginScreen(
                viewModel = authVm,
                onAuthenticated = { user ->
                    val encoded = Uri.encode(user.name)
                    navController.navigate("game/$encoded") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = "game/{userName}",
            arguments = listOf(navArgument("userName") { type = NavType.StringType })
        ) { backStackEntry ->
            val userName = Uri.decode(backStackEntry.arguments?.getString("userName").orEmpty())
            val gameVm: GameViewModel = viewModel(
                factory = GameViewModel.factory(container.gameRepository)
            )
            GameScreen(
                vm = gameVm,
                userName = userName,
                onOpenRanking = { navController.navigate("ranking") },
                onFinish = { score, correct, total ->
                    val encoded = Uri.encode(userName)
                    navController.navigate("result/$encoded/$score/$correct/$total") {
                        popUpTo("game/{userName}") { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = "result/{userName}/{score}/{correct}/{total}",
            arguments = listOf(
                navArgument("userName") { type = NavType.StringType },
                navArgument("score") { type = NavType.IntType },
                navArgument("correct") { type = NavType.IntType },
                navArgument("total") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val userName = Uri.decode(backStackEntry.arguments?.getString("userName").orEmpty())
            val score = backStackEntry.arguments?.getInt("score") ?: 0
            val correct = backStackEntry.arguments?.getInt("correct") ?: 0
            val total = backStackEntry.arguments?.getInt("total") ?: 10
            ResultScreen(
                userName = userName,
                score = score,
                correct = correct,
                total = total,
                onPlayAgain = {
                    val encoded = Uri.encode(userName)
                    navController.navigate("game/$encoded") {
                        popUpTo("result/{userName}/{score}/{correct}/{total}") { inclusive = true }
                    }
                },
                onViewRanking = { navController.navigate("ranking") }
            )
        }

        composable("ranking") {
            val rankingVm: RankingViewModel = viewModel(
                factory = RankingViewModel.factory(container.rankingRepository)
            )
            RankingScreen(
                viewModel = rankingVm,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
