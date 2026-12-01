package com.equipo.ecoquiz.features.game

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

data class ScoreRequest(
    val userName: String,
    val points: Int
)

interface GameService {
    @GET("questions")
    suspend fun getQuestions(): List<Question>

    @POST("scores")
    suspend fun postScore(@Body body: ScoreRequest)
}
