package com.equipo.ecoquiz.features.game

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionRotationTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun makePool(count: Int, category: String = "reciclaje"): List<Question> = (1..count).map { i ->
        Question(
            id = "$category-$i",
            text = "Pregunta $i",
            options = listOf("A", "B", "C", "D"),
            correctIndex = 0,
            category = category,
            explanation = "Explicación $i"
        )
    }

    @Test
    fun `two consecutive classic games do not repeat questions while unseen questions remain`() = runTest {
        val pool = makePool(20)
        val tracker = InMemorySeenQuestionsTracker()
        val dao = object : QuestionDao {
            override suspend fun getAll(): List<Question> = pool
            override suspend fun getByCategory(category: String): List<Question> = pool
            override suspend fun saveAll(questions: List<Question>) = Unit
        }
        val service = object : GameService {
            override suspend fun getQuestions(category: String?): List<Question> = pool
            override suspend fun postScore(body: ScoreRequest) = Unit
        }
        val repo = GameRepository(service, dao)

        // Game 1: play all 10 questions
        val vm1 = GameViewModel(repo, initialCategory = "reciclaje", seenTracker = tracker)
        runCurrent()
        val game1Ids = vm1.state.value.questions.map { it.id }.toSet()
        assertEquals(10, game1Ids.size)
        repeat(10) {
            vm1.answer(0, "Manuel", "sub-1")
            vm1.nextQuestion("Manuel", "sub-1")
            runCurrent()
        }

        // Game 2: must select the other 10 unseen questions with ZERO overlap
        val vm2 = GameViewModel(repo, initialCategory = "reciclaje", seenTracker = tracker)
        runCurrent()
        val game2Ids = vm2.state.value.questions.map { it.id }.toSet()
        assertEquals(10, game2Ids.size)
        assertTrue(game1Ids.intersect(game2Ids).isEmpty())
        repeat(10) {
            vm2.answer(0, "Manuel", "sub-1")
            vm2.nextQuestion("Manuel", "sub-1")
            runCurrent()
        }

        // Game 3: all 20 seen -> cycle resets cleanly and returns 10 playable questions
        val vm3 = GameViewModel(repo, initialCategory = "reciclaje", seenTracker = tracker)
        runCurrent()
        assertEquals(10, vm3.state.value.questions.size)
        assertTrue(tracker.getSeenIds("reciclaje").isEmpty())
    }

    @Test
    fun `selector prioritizes remaining unseen questions before refilling when pool is partially seen`() {
        val pool = makePool(12, category = "energia")
        val tracker = InMemorySeenQuestionsTracker()
        pool.take(9).forEach { tracker.markSeen("energia", it.id) }

        val deck = QuestionRotationSelector.selectDeck(
            pool = pool,
            tracker = tracker,
            scopeKey = "energia",
            limit = 10,
            shuffle = { it }
        )

        assertEquals(10, deck.size)
        // First 3 questions MUST be the 3 unseen ones (energia-10, energia-11, energia-12)
        assertEquals(listOf("energia-10", "energia-11", "energia-12"), deck.take(3).map { it.id })
        // Scope was automatically reset for the next cycle
        assertTrue(tracker.getSeenIds("energia").isEmpty())
    }

    @Test
    fun `scopeKey isolates categories in classic mode and uses global all scope in endless mode`() {
        assertEquals("reciclaje", QuestionRotationSelector.scopeKey(" Reciclaje ", GameMode.CLASSIC))
        assertEquals("all", QuestionRotationSelector.scopeKey(null, GameMode.CLASSIC))
        assertEquals("all", QuestionRotationSelector.scopeKey("energia", GameMode.RANKED_ENDLESS))
    }
}
