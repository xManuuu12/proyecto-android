package com.equipo.ecoquiz.features.home

import com.equipo.ecoquiz.features.game.GameRepository
import com.equipo.ecoquiz.features.game.GameService
import com.equipo.ecoquiz.features.game.GameViewModel
import com.equipo.ecoquiz.features.game.Question
import com.equipo.ecoquiz.features.game.QuestionDao
import com.equipo.ecoquiz.features.game.ScoreRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EcoRankTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `eco rank resolves correct tier across XP thresholds`() {
        assertEquals(EcoRank.SEED, EcoRank.fromXp(0))
        assertEquals(EcoRank.SEED, EcoRank.fromXp(99))
        assertEquals(EcoRank.SPROUT, EcoRank.fromXp(100))
        assertEquals(EcoRank.SPROUT, EcoRank.fromXp(299))
        assertEquals(EcoRank.GREEN_GUARDIAN, EcoRank.fromXp(300))
        assertEquals(EcoRank.GREEN_GUARDIAN, EcoRank.fromXp(599))
        assertEquals(EcoRank.ECO_HERO, EcoRank.fromXp(600))
        assertEquals(EcoRank.ECO_HERO, EcoRank.fromXp(1500))
    }

    @Test
    fun `eco rank progress stays bounded between 0 and 1`() {
        assertEquals(0f, EcoRank.progressToNext(0), 0.001f)
        assertEquals(0.5f, EcoRank.progressToNext(50), 0.001f)
        assertEquals(0f, EcoRank.progressToNext(100), 0.001f)
        assertEquals(0.5f, EcoRank.progressToNext(200), 0.001f)
        assertEquals(1f, EcoRank.progressToNext(600), 0.001f)
        assertEquals(1f, EcoRank.progressToNext(1200), 0.001f)
    }

    @Test
    fun `quiz categories expose expected backend query keys`() {
        assertNull(QuizCategory.ALL.apiKey)
        assertEquals("reciclaje", QuizCategory.RECYCLING.apiKey)
        assertEquals("energia", QuizCategory.ENERGY.apiKey)
        assertEquals("habitos", QuizCategory.HABITS.apiKey)
        assertEquals(4, QuizCategory.entries.size)
    }

    @Test
    fun `game view model loads questions for provided initial category`() = runTest {
        var requestedCategory: String? = "unset"
        val repo = GameRepository(
            api = object : GameService {
                override suspend fun getQuestions(category: String?): List<Question> {
                    requestedCategory = category
                    return listOf(
                        Question(
                            id = "q-rec-1",
                            text = "¿Dónde va el vidrio?",
                            options = listOf("Verde", "Azul", "Amarillo", "Gris"),
                            correctIndex = 0,
                            category = "reciclaje",
                            explanation = "Contenedor verde."
                        )
                    )
                }

                override suspend fun postScore(body: ScoreRequest) = Unit
            },
            dao = object : QuestionDao {
                override suspend fun getAll(): List<Question> = emptyList()
                override suspend fun getByCategory(category: String): List<Question> = emptyList()
                override suspend fun saveAll(questions: List<Question>) = Unit
            }
        )

        val vm = GameViewModel(repo = repo, initialCategory = "reciclaje")
        advanceUntilIdle()

        assertEquals("reciclaje", requestedCategory)
        assertEquals(1, vm.state.value.questions.size)
        assertEquals("reciclaje", vm.state.value.questions.first().category)
    }

    @Test
    fun `detectLevelUp returns new rank only when crossing threshold`() {
        assertNull(EcoRank.detectLevelUp(0, 80))
        assertNull(EcoRank.detectLevelUp(100, 290))
        assertEquals(EcoRank.SPROUT, EcoRank.detectLevelUp(80, 100))
        assertEquals(EcoRank.GREEN_GUARDIAN, EcoRank.detectLevelUp(250, 320))
        assertEquals(EcoRank.ECO_HERO, EcoRank.detectLevelUp(580, 610))
        assertEquals(EcoRank.GREEN_GUARDIAN, EcoRank.detectLevelUp(50, 350))
        assertNull(EcoRank.detectLevelUp(650, 750))
    }

    @Test
    fun `eco avatars unlock progressively with XP thresholds`() {
        assertTrue(EcoAvatar.INITIAL.isUnlocked(0))
        assertFalse(EcoAvatar.SPROUT.isUnlocked(99))
        assertTrue(EcoAvatar.SPROUT.isUnlocked(100))
        assertFalse(EcoAvatar.SHIELD.isUnlocked(299))
        assertTrue(EcoAvatar.SHIELD.isUnlocked(300))
        assertFalse(EcoAvatar.CROWN.isUnlocked(599))
        assertTrue(EcoAvatar.CROWN.isUnlocked(600))
    }

    @Test
    fun `fromNameOrNull safely parses rank route argument`() {
        assertEquals(EcoRank.SPROUT, EcoRank.fromNameOrNull("SPROUT"))
        assertEquals(EcoRank.ECO_HERO, EcoRank.fromNameOrNull("eco_hero"))
        assertNull(EcoRank.fromNameOrNull(null))
        assertNull(EcoRank.fromNameOrNull("INVALID"))
    }

    @Test
    fun `daily streak calculator increments across consecutive days and resets after gap`() {
        val day1 = DailyStreakCalculator.recordActivity(0, null, todayEpochDay = 20_000L)
        assertEquals(1, day1.streak)
        assertEquals(20_000L, day1.lastActiveEpochDay)

        // Same day activity keeps streak unchanged
        val sameDay = DailyStreakCalculator.recordActivity(day1.streak, day1.lastActiveEpochDay, todayEpochDay = 20_000L)
        assertEquals(1, sameDay.streak)

        // Next consecutive day increments streak
        val day2 = DailyStreakCalculator.recordActivity(sameDay.streak, sameDay.lastActiveEpochDay, todayEpochDay = 20_001L)
        assertEquals(2, day2.streak)
        assertEquals(2, DailyStreakCalculator.effectiveStreak(day2.streak, day2.lastActiveEpochDay, todayEpochDay = 20_002L))

        // Skipping a full day expires effectiveStreak and resets next activity to 1
        assertEquals(0, DailyStreakCalculator.effectiveStreak(day2.streak, day2.lastActiveEpochDay, todayEpochDay = 20_003L))
        val afterGap = DailyStreakCalculator.recordActivity(day2.streak, day2.lastActiveEpochDay, todayEpochDay = 20_003L)
        assertEquals(1, afterGap.streak)
        assertEquals(20_003L, afterGap.lastActiveEpochDay)
    }

    @Test
    fun `player progress merger preserves highest XP games and valid unlocked avatar`() {
        val local = PlayerProgress(totalXp = 120, gamesPlayed = 2, selectedAvatar = EcoAvatar.SPROUT)
        val mergedFromCloud = PlayerProgressMerger.merge(local, remoteXp = 340, remoteGamesPlayed = 6)

        assertEquals(340, mergedFromCloud.totalXp)
        assertEquals(6, mergedFromCloud.gamesPlayed)
        assertEquals(EcoAvatar.SPROUT, mergedFromCloud.selectedAvatar)

        val localAhead = PlayerProgress(totalXp = 450, gamesPlayed = 8, selectedAvatar = EcoAvatar.SHIELD)
        val mergedOfflineAhead = PlayerProgressMerger.merge(localAhead, remoteXp = 200, remoteGamesPlayed = 4)
        assertEquals(450, mergedOfflineAhead.totalXp)
        assertEquals(8, mergedOfflineAhead.gamesPlayed)
        assertEquals(EcoAvatar.SHIELD, mergedOfflineAhead.selectedAvatar)
    }
}
