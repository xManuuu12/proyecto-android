package com.equipo.ecoquiz.features.game

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class ScoreRequest(
    val userName: String,
    val points: Int,
    val userId: String? = null
)

data class XpSyncRequest(
    val userId: String,
    val userName: String,
    val totalXp: Int,
    val gamesPlayed: Int
)

data class PlayerProgressResponse(
    val userId: String? = null,
    val totalXp: Int = 0,
    val gamesPlayed: Int = 0,
    val bestScore: Int = 0
)

interface GameService {
    @GET("questions")
    suspend fun getQuestions(@Query("category") category: String? = null): List<Question>

    @POST("scores")
    suspend fun postScore(@Body body: ScoreRequest)

    @PATCH("scores/xp")
    suspend fun syncPlayerXp(@Body body: XpSyncRequest): PlayerProgressResponse = PlayerProgressResponse()

    @GET("scores/profile/{userId}")
    suspend fun getPlayerProgress(@Path("userId") userId: String): PlayerProgressResponse = PlayerProgressResponse()
}
