package com.equipo.ecoquiz.features.ranking

import retrofit2.http.GET

interface RankingService {
    @GET("scores")
    suspend fun getRanking(): List<Score>
}
