package com.equipo.ecoquiz.features.ranking

class RankingRepository(
    private val api: RankingService
) {
    suspend fun getTopScores(): Result<List<Score>> = runCatching {
        api.getRanking()
            .sortedWith(
                compareByDescending<Score> { it.points }
                    .thenBy { it.createdAt ?: "" }
            )
            .take(TOP_LIMIT)
    }

    companion object {
        const val TOP_LIMIT = 10
    }
}
