package com.equipo.ecoquiz.features.profile

import com.equipo.ecoquiz.features.home.EcoRank
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

object EcoImpactCalculator {
    const val KG_CO2_PER_CORRECT = 1.5

    fun accuracyPercent(correct: Int, total: Int): Int {
        if (total <= 0) return 0
        val clamped = correct.coerceIn(0, total)
        return ((clamped.toDouble() / total.toDouble()) * 100.0).roundToInt()
    }

    fun badgeForRound(correct: Int, total: Int): EcoRank {
        val pct = accuracyPercent(correct, total)
        return when {
            pct >= 90 -> EcoRank.ECO_HERO
            pct >= 70 -> EcoRank.GREEN_GUARDIAN
            pct >= 40 -> EcoRank.SPROUT
            else -> EcoRank.SEED
        }
    }

    fun co2SavedKg(correctCount: Int): Double =
        correctCount.coerceAtLeast(0) * KG_CO2_PER_CORRECT
}

data class ProfileStats(
    val bestScore: Int = 0,
    val bestStreak: Int = 0,
    val totalCo2SavedKg: Double = 0.0,
    val recentGames: List<GameHistoryEntry> = emptyList()
)

class ProfileRepository(
    private val dao: GameHistoryDao
) {
    suspend fun recordGame(entry: GameHistoryEntry) {
        dao.insert(entry)
    }

    fun observeStats(accountId: String, recentLimit: Int = 10): Flow<ProfileStats> =
        dao.observeByAccount(accountId).map { entries -> summarize(entries, recentLimit) }

    suspend fun getStats(accountId: String, recentLimit: Int = 10): ProfileStats =
        summarize(dao.getAllByAccount(accountId), recentLimit)

    companion object {
        fun summarize(entries: List<GameHistoryEntry>, recentLimit: Int = 10): ProfileStats {
            if (entries.isEmpty()) return ProfileStats()
            val sorted = entries.sortedByDescending { it.playedAt }
            return ProfileStats(
                bestScore = sorted.maxOf { it.score },
                bestStreak = sorted.maxOf { it.maxStreak },
                totalCo2SavedKg = EcoImpactCalculator.co2SavedKg(sorted.sumOf { it.correctCount }),
                recentGames = sorted.take(recentLimit)
            )
        }
    }
}
