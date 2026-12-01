package com.equipo.ecoquiz.features.ranking

class RankingRepository(
    private val api: RankingService
) {
    suspend fun getTopScores(): Result<List<Score>> = runCatching {
        api.getRanking()
    }
}
