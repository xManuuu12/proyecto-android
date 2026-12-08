package com.equipo.ecoquiz.core.di

import android.content.Context
import com.equipo.ecoquiz.core.database.AppDatabase
import com.equipo.ecoquiz.core.network.ApiClient
import com.equipo.ecoquiz.features.auth.AuthRepository
import com.equipo.ecoquiz.features.game.GameRepository
import com.equipo.ecoquiz.features.game.SeenQuestionsStore
import com.equipo.ecoquiz.features.game.SeenQuestionsTracker
import com.equipo.ecoquiz.features.profile.ProfileRepository
import com.equipo.ecoquiz.features.ranking.RankingRepository

class AppContainer(context: Context) {
    private val database: AppDatabase = AppDatabase.getInstance(context)

    val authRepository: AuthRepository by lazy {
        AuthRepository(ApiClient.auth)
    }

    val gameRepository: GameRepository by lazy {
        GameRepository(
            api = ApiClient.game,
            dao = database.questionDao()
        )
    }

    val seenQuestionsTracker: SeenQuestionsTracker by lazy {
        SeenQuestionsStore(context)
    }

    val profileRepository: ProfileRepository by lazy {
        ProfileRepository(database.gameHistoryDao())
    }

    val rankingRepository: RankingRepository by lazy {
        RankingRepository(ApiClient.ranking)
    }
}
