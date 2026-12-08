package com.equipo.ecoquiz.features.game

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

data class ScoreRequest(
    val userName: String,
    val points: Int,
    val userId: String? = null
)

interface GameService {
    @GET("questions")
    suspend fun getQuestions(@Query("category") category: String? = null): List<Question>

    @POST("scores")
    suspend fun postScore(@Body body: ScoreRequest)
}
