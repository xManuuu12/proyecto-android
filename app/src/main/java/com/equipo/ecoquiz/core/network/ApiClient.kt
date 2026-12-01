package com.equipo.ecoquiz.core.network

import com.equipo.ecoquiz.BuildConfig
import com.equipo.ecoquiz.features.auth.AuthService
import com.equipo.ecoquiz.features.game.GameService
import com.equipo.ecoquiz.features.ranking.RankingService
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val auth: AuthService by lazy { retrofit.create(AuthService::class.java) }
    val game: GameService by lazy { retrofit.create(GameService::class.java) }
    val ranking: RankingService by lazy { retrofit.create(RankingService::class.java) }
}
