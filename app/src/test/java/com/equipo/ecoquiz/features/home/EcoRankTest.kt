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
import org.junit.Assert.assertNull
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
}
