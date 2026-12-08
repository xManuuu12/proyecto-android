package com.equipo.ecoquiz.features.game

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class InMemoryQuestionDao(initial: List<Question> = emptyList()) : QuestionDao {
        private val items = LinkedHashMap<String, Question>().apply {
            initial.forEach { put(it.id, it) }
        }

        override suspend fun getAll(): List<Question> = items.values.toList()

        override suspend fun getByCategory(category: String): List<Question> =
            items.values.filter { it.category == category }

        override suspend fun saveAll(questions: List<Question>) {
            questions.forEach { items[it.id] = it }
        }
    }

    private class FakeGameService(
        private val questionsProvider: suspend (String?) -> List<Question>,
        private val postScoreHandler: suspend (ScoreRequest) -> Unit = {}
    ) : GameService {
        val postedScores = mutableListOf<ScoreRequest>()
        var lastRequestedCategory: String? = "unset"
            private set

        override suspend fun getQuestions(category: String?): List<Question> {
            lastRequestedCategory = category
            return questionsProvider(category)
        }

        override suspend fun postScore(body: ScoreRequest) {
            postedScores.add(body)
            postScoreHandler(body)
        }
    }

    private fun sampleQuestions(count: Int): List<Question> = (1..count).map { i ->
        Question(
            id = "q-$i",
            text = "Pregunta $i",
            options = listOf("Opción A", "Opción B", "Opción C", "Opción D"),
            correctIndex = i % 4,
            category = "reciclaje",
            explanation = "Explicación $i"
        )
    }

    @Test
    fun `classic mode loads at most 10 questions and propagates offline state`() = runTest {
        val dao = InMemoryQuestionDao(sampleQuestions(15))
        val service = FakeGameService(
            questionsProvider = { throw IOException("Modo avión") }
        )
        val vm = GameViewModel(GameRepository(service, dao))

        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertFalse(state.isEndless)
        assertTrue(state.isOffline)
        assertEquals(10, state.questions.size)
        assertEquals(0, state.current)
        assertEquals(0, state.score)
    }

    @Test
    fun `correct answer adds 10 points increments correctCount and advances after delay`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        advanceUntilIdle()

        val firstQuestion = vm.state.value.questions[0]
        vm.answer(firstQuestion.correctIndex, "Manuel")

        assertEquals(10, vm.state.value.score)
        assertEquals(1, vm.state.value.correctCount)
        assertEquals(firstQuestion.correctIndex, vm.state.value.selectedOption)
        assertEquals(0, vm.state.value.current)

        advanceUntilIdle()

        assertEquals(1, vm.state.value.current)
        assertNull(vm.state.value.selectedOption)
        assertFalse(vm.state.value.finished)
    }

    @Test
    fun `incorrect answer keeps score and correctCount unchanged and advances after delay`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        advanceUntilIdle()

        val firstQuestion = vm.state.value.questions[0]
        val wrongIndex = (firstQuestion.correctIndex + 1) % firstQuestion.options.size
        vm.answer(wrongIndex, "Manuel")

        assertEquals(0, vm.state.value.score)
        assertEquals(0, vm.state.value.correctCount)
        assertEquals(wrongIndex, vm.state.value.selectedOption)

        advanceUntilIdle()

        assertEquals(1, vm.state.value.current)
        assertNull(vm.state.value.selectedOption)
        assertFalse(vm.state.value.finished)
    }

    @Test
    fun `double tap while selectedOption is active is ignored`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        advanceUntilIdle()

        val firstQuestion = vm.state.value.questions[0]
        val wrongIndex = (firstQuestion.correctIndex + 1) % firstQuestion.options.size

        vm.answer(firstQuestion.correctIndex, "Manuel")
        advanceTimeBy(200)
        vm.answer(firstQuestion.correctIndex, "Manuel")
        vm.answer(wrongIndex, "Manuel")

        assertEquals(10, vm.state.value.score)
        assertEquals(1, vm.state.value.correctCount)
        assertEquals(firstQuestion.correctIndex, vm.state.value.selectedOption)

        advanceUntilIdle()

        assertEquals(1, vm.state.value.current)
        assertEquals(10, vm.state.value.score)
        assertEquals(1, vm.state.value.correctCount)
    }

    @Test
    fun `classic mode finishes cleanly without submitting score to Global Ranking`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(2) })
        val vm = GameViewModel(
            repo = GameRepository(service, InMemoryQuestionDao()),
            initialCategory = "reciclaje",
            initialMode = GameMode.CLASSIC
        )
        advanceUntilIdle()

        val q1 = vm.state.value.questions[0]
        vm.answer(q1.correctIndex, "Manuel", "google-sub-1")
        advanceUntilIdle()

        val q2 = vm.state.value.questions[1]
        val wrongIndex = (q2.correctIndex + 1) % q2.options.size
        vm.answer(wrongIndex, "Manuel", "google-sub-1")
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.finished)
        assertEquals(10, state.score)
        assertEquals(1, state.correctCount)
        assertTrue(service.postedScores.isEmpty())
    }

    @Test
    fun `ranked endless mode loads all topics reshuffles infinitely and ends on 3rd mistake submitting score`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })
        val vm = GameViewModel(
            repo = GameRepository(service, InMemoryQuestionDao()),
            initialCategory = "energia",
            initialMode = GameMode.RANKED_ENDLESS
        )
        advanceUntilIdle()

        // Ranked endless always queries all categories (null) and starts with 3 lives
        assertNull(service.lastRequestedCategory)
        assertTrue(vm.state.value.isEndless)
        assertEquals(3, vm.state.value.lives)

        // Answer 4 questions correctly across a 3-question pool -> must reshuffle without repeating immediately
        var lastId = ""
        repeat(4) {
            val q = vm.state.value.questions[vm.state.value.current]
            if (it == 3) {
                assertNotEquals(lastId, q.id)
            }
            lastId = q.id
            vm.answer(q.correctIndex, "Manuel", "google-sub-123")
            advanceUntilIdle()
        }

        assertFalse(vm.state.value.finished)
        assertEquals(40, vm.state.value.score)
        assertEquals(4, vm.state.value.correctCount)
        assertEquals(3, vm.state.value.lives)

        // 3 wrong answers exhaust lives and finish the endless run
        repeat(3) { mistake ->
            val q = vm.state.value.questions[vm.state.value.current]
            val wrong = (q.correctIndex + 1) % q.options.size
            vm.answer(wrong, "Manuel", "google-sub-123")
            advanceUntilIdle()
            assertEquals(2 - mistake, vm.state.value.lives)
        }

        val state = vm.state.value
        assertTrue(state.finished)
        assertTrue(state.scoreSynced)
        assertEquals(0, state.lives)
        assertEquals(40, state.score)
        assertEquals(4, state.correctCount)
        assertEquals(7, state.answeredCount)
        assertEquals(
            listOf(ScoreRequest(userName = "Manuel", points = 40, userId = "google-sub-123")),
            service.postedScores
        )
    }

    @Test
    fun `ranked endless mode offline sets finished true and scoreSynced false without crashing`() = runTest {
        val dao = InMemoryQuestionDao(sampleQuestions(2))
        val service = FakeGameService(
            questionsProvider = { throw IOException("Offline") },
            postScoreHandler = { throw IOException("Offline") }
        )
        val vm = GameViewModel(
            repo = GameRepository(service, dao),
            initialMode = GameMode.RANKED_ENDLESS
        )
        advanceUntilIdle()

        repeat(3) {
            val q = vm.state.value.questions[vm.state.value.current]
            val wrong = (q.correctIndex + 1) % q.options.size
            vm.answer(wrong, "Manuel", "guest:manuel")
            advanceUntilIdle()
        }

        val state = vm.state.value
        assertTrue(state.isOffline)
        assertTrue(state.finished)
        assertFalse(state.scoreSynced)
        assertEquals(0, state.lives)
        assertEquals(0, state.score)
    }

    @Test
    fun `loadGame resets score lives and finished state for a new round`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(1) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        advanceUntilIdle()

        val q = vm.state.value.questions[0]
        vm.answer(q.correctIndex, "Manuel")
        advanceUntilIdle()
        assertTrue(vm.state.value.finished)
        assertEquals(10, vm.state.value.score)

        vm.loadGame()
        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.finished)
        assertFalse(state.isLoading)
        assertEquals(0, state.score)
        assertEquals(0, state.correctCount)
        assertEquals(0, state.current)
        assertEquals(3, state.lives)
    }

    @Test
    fun `fifty-fifty lifeline requires Sprout rank eliminates 2 wrong options and is single-use`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })

        val lockedVm = GameViewModel(
            repo = GameRepository(service, InMemoryQuestionDao()),
            initialMode = GameMode.RANKED_ENDLESS,
            initialPlayerXp = 50
        )
        advanceUntilIdle()
        assertFalse(lockedVm.state.value.fiftyFiftyUnlocked)
        lockedVm.useFiftyFifty()
        assertTrue(lockedVm.state.value.eliminatedOptionIndices.isEmpty())

        val unlockedVm = GameViewModel(
            repo = GameRepository(service, InMemoryQuestionDao()),
            initialMode = GameMode.RANKED_ENDLESS,
            initialPlayerXp = 100
        )
        advanceUntilIdle()
        assertTrue(unlockedVm.state.value.fiftyFiftyUnlocked)
        assertFalse(unlockedVm.state.value.skipUnlocked)

        val q = unlockedVm.state.value.questions[0]
        unlockedVm.useFiftyFifty()
        val eliminated = unlockedVm.state.value.eliminatedOptionIndices
        assertEquals(2, eliminated.size)
        assertFalse(q.correctIndex in eliminated)
        assertTrue(unlockedVm.state.value.fiftyFiftyUsed)

        // Tapping an eliminated option is ignored
        unlockedVm.answer(eliminated.first(), "Manuel", "sub-1")
        assertNull(unlockedVm.state.value.selectedOption)

        // Answering the correct option clears eliminated options on next question
        unlockedVm.answer(q.correctIndex, "Manuel", "sub-1")
        advanceUntilIdle()
        assertTrue(unlockedVm.state.value.eliminatedOptionIndices.isEmpty())
        assertFalse(unlockedVm.state.value.canActivateFiftyFifty)
    }

    @Test
    fun `skip lifeline requires Green Guardian rank advances without losing lives and is single-use`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })
        val vm = GameViewModel(
            repo = GameRepository(service, InMemoryQuestionDao()),
            initialMode = GameMode.RANKED_ENDLESS,
            initialPlayerXp = 300
        )
        advanceUntilIdle()

        assertTrue(vm.state.value.fiftyFiftyUnlocked)
        assertTrue(vm.state.value.skipUnlocked)
        val initialQuestionId = vm.state.value.questions[0].id

        vm.useSkip()

        assertTrue(vm.state.value.skipUsed)
        assertFalse(vm.state.value.canActivateSkip)
        assertEquals(3, vm.state.value.lives)
        assertEquals(1, vm.state.value.current)
        assertNotEquals(initialQuestionId, vm.state.value.questions[vm.state.value.current].id)

        // Second skip does nothing
        vm.useSkip()
        assertEquals(1, vm.state.value.current)
    }

    @Test
    fun `tracks currentStreak and preserves maxStreak across mistakes`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(4) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        advanceUntilIdle()

        // 2 correct in a row -> streak 2, maxStreak 2
        repeat(2) {
            val q = vm.state.value.questions[vm.state.value.current]
            vm.answer(q.correctIndex, "Manuel")
            advanceUntilIdle()
        }
        assertEquals(2, vm.state.value.currentStreak)
        assertEquals(2, vm.state.value.maxStreak)

        // 1 wrong -> streak resets to 0, maxStreak remains 2
        val q3 = vm.state.value.questions[vm.state.value.current]
        vm.answer((q3.correctIndex + 1) % q3.options.size, "Manuel")
        advanceUntilIdle()
        assertEquals(0, vm.state.value.currentStreak)
        assertEquals(2, vm.state.value.maxStreak)

        // 1 correct -> streak 1, maxStreak still 2
        val q4 = vm.state.value.questions[vm.state.value.current]
        vm.answer(q4.correctIndex, "Manuel")
        advanceUntilIdle()
        assertEquals(1, vm.state.value.currentStreak)
        assertEquals(2, vm.state.value.maxStreak)
    }
}
