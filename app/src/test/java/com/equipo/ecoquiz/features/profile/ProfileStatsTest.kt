package com.equipo.ecoquiz.features.profile

import com.equipo.ecoquiz.features.home.EcoRank
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileStatsTest {

    private class FakeGameHistoryDao : GameHistoryDao {
        private val entries = MutableStateFlow<List<GameHistoryEntry>>(emptyList())
        private var nextId = 1L

        override suspend fun insert(entry: GameHistoryEntry) {
            val saved = if (entry.id == 0L) entry.copy(id = nextId++) else entry
            entries.value = entries.value + saved
        }

        override suspend fun getAllByAccount(accountId: String): List<GameHistoryEntry> =
            entries.value
                .filter { it.accountId == accountId }
                .sortedByDescending { it.playedAt }

        override fun observeByAccount(accountId: String): Flow<List<GameHistoryEntry>> =
            entries.map { list ->
                list.filter { it.accountId == accountId }.sortedByDescending { it.playedAt }
            }
    }

    @Test
    fun `badgeForRound maps accuracy percentage to expected eco rank tiers`() {
        assertEquals(EcoRank.SEED, EcoImpactCalculator.badgeForRound(0, 10))
        assertEquals(EcoRank.SEED, EcoImpactCalculator.badgeForRound(3, 10))
        assertEquals(EcoRank.SPROUT, EcoImpactCalculator.badgeForRound(4, 10))
        assertEquals(EcoRank.SPROUT, EcoImpactCalculator.badgeForRound(6, 10))
        assertEquals(EcoRank.GREEN_GUARDIAN, EcoImpactCalculator.badgeForRound(7, 10))
        assertEquals(EcoRank.GREEN_GUARDIAN, EcoImpactCalculator.badgeForRound(8, 10))
        assertEquals(EcoRank.ECO_HERO, EcoImpactCalculator.badgeForRound(9, 10))
        assertEquals(EcoRank.ECO_HERO, EcoImpactCalculator.badgeForRound(10, 10))
        assertEquals(EcoRank.SEED, EcoImpactCalculator.badgeForRound(0, 0))
    }

    @Test
    fun `co2SavedKg multiplies correct answers by 1_5 kg safely`() {
        assertEquals(0.0, EcoImpactCalculator.co2SavedKg(0), 0.001)
        assertEquals(0.0, EcoImpactCalculator.co2SavedKg(-3), 0.001)
        assertEquals(15.0, EcoImpactCalculator.co2SavedKg(10), 0.001)
        assertEquals(10.5, EcoImpactCalculator.co2SavedKg(7), 0.001)
    }

    @Test
    fun `profile repository records games isolates accounts and aggregates stats`() = runTest {
        val dao = FakeGameHistoryDao()
        val repo = ProfileRepository(dao)

        repo.recordGame(
            GameHistoryEntry(
                accountId = "google-1",
                userName = "Manuel",
                score = 70,
                correctCount = 7,
                totalQuestions = 10,
                maxStreak = 4,
                category = "reciclaje",
                playedAt = 1_000L
            )
        )
        repo.recordGame(
            GameHistoryEntry(
                accountId = "google-1",
                userName = "Manuel",
                score = 130,
                correctCount = 13,
                totalQuestions = 16,
                maxStreak = 8,
                category = null,
                isEndless = true,
                playedAt = 2_000L
            )
        )
        repo.recordGame(
            GameHistoryEntry(
                accountId = "other-user",
                userName = "Ana",
                score = 500,
                correctCount = 50,
                totalQuestions = 53,
                maxStreak = 20,
                category = null,
                isEndless = true,
                playedAt = 3_000L
            )
        )

        val stats = repo.observeStats("google-1").first()

        assertEquals(130, stats.bestScore)
        assertEquals(8, stats.bestStreak)
        assertEquals(30.0, stats.totalCo2SavedKg, 0.001)
        assertEquals(2, stats.recentGames.size)
        assertEquals(2_000L, stats.recentGames[0].playedAt)
        assertTrue(stats.recentGames[0].isEndless)
        assertEquals(1_000L, stats.recentGames[1].playedAt)
    }
}
