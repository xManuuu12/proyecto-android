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

        override suspend fun getQuestions(category: String?): List<Question> =
            questionsProvider(category)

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
    fun `init loads at most 10 questions and propagates offline state`() = runTest {
        val dao = InMemoryQuestionDao(sampleQuestions(15))
        val service = FakeGameService(
            questionsProvider = { throw IOException("Modo avión") }
        )
        val vm = GameViewModel(GameRepository(service, dao))

        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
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
        // Second tap before 650ms transition completes must be ignored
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
    fun `answering last question sets finished true and syncs final score`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(2) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        advanceUntilIdle()

        val q1 = vm.state.value.questions[0]
        vm.answer(q1.correctIndex, "Manuel")
        advanceUntilIdle()

        val q2 = vm.state.value.questions[1]
        val wrongIndex = (q2.correctIndex + 1) % q2.options.size
        vm.answer(wrongIndex, "Manuel")
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.finished)
        assertTrue(state.scoreSynced)
        assertEquals(10, state.score)
        assertEquals(1, state.correctCount)
        assertEquals(listOf(ScoreRequest(userName = "Manuel", points = 10)), service.postedScores)
    }

    @Test
    fun `answering last question offline sets finished true and scoreSynced false without crashing`() = runTest {
        val dao = InMemoryQuestionDao(sampleQuestions(1))
        val service = FakeGameService(
            questionsProvider = { throw IOException("Offline") },
            postScoreHandler = { throw IOException("Offline") }
        )
        val vm = GameViewModel(GameRepository(service, dao))
        advanceUntilIdle()

        val onlyQuestion = vm.state.value.questions[0]
        vm.answer(onlyQuestion.correctIndex, "Manuel")
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.isOffline)
        assertTrue(state.finished)
        assertFalse(state.scoreSynced)
        assertEquals(10, state.score)
        assertEquals(1, state.correctCount)
    }

    @Test
    fun `loadGame resets score and finished state for a new round`() = runTest {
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
    }

    @Test
    fun `answering last question forwards account userId in ScoreRequest`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(1) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        advanceUntilIdle()

        val q = vm.state.value.questions[0]
        vm.answer(q.correctIndex, "Manuel", "google-sub-123")
        advanceUntilIdle()

        assertEquals(
            listOf(ScoreRequest(userName = "Manuel", points = 10, userId = "google-sub-123")),
            service.postedScores
        )
    }
}
