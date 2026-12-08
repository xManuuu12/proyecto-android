package com.equipo.ecoquiz.features.ranking

data class Score(
    val userName: String,
    val points: Int,
    val createdAt: String? = null,
    val userId: String? = null,
    val totalXp: Int? = null
) {
    val effectiveXp: Int
        get() = maxOf(totalXp ?: 0, points)
}

data class PlayerStanding(
    val rankPosition: Int,
    val score: Score,
    val pointsToNext: Int?,
    val nextPlayerName: String?
)

fun findPlayerStanding(
    scores: List<Score>,
    currentUserId: String?,
    currentUserName: String?
): PlayerStanding? {
    val cleanId = currentUserId?.trim()?.takeIf { it.isNotEmpty() }
    val cleanName = currentUserName?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    if (cleanId == null && cleanName == null) return null

    val index = scores.indexOfFirst { score ->
        val scoreId = score.userId?.trim()?.takeIf { it.isNotEmpty() }
        when {
            cleanId != null && scoreId != null -> scoreId == cleanId
            cleanName != null -> score.userName.trim().lowercase() == cleanName
            else -> false
        }
    }
    if (index < 0) return null

    val mine = scores[index]
    if (index == 0) {
        return PlayerStanding(
            rankPosition = 1,
            score = mine,
            pointsToNext = null,
            nextPlayerName = null
        )
    }
    val above = scores[index - 1]
    val gap = (above.points - mine.points).let { diff -> if (diff <= 0) 10 else diff }
    return PlayerStanding(
        rankPosition = index + 1,
        score = mine,
        pointsToNext = gap,
        nextPlayerName = above.userName
    )
}
