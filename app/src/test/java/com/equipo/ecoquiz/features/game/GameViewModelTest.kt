package com.equipo.ecoquiz.features.game

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
            explanation = "Explicación educativa $i"
        )
    }

    @Test
    fun `classic mode loads at most 10 questions starts 15s timer and propagates offline state`() = runTest {
        val dao = InMemoryQuestionDao(sampleQuestions(15))
        val service = FakeGameService(
            questionsProvider = { throw IOException("Modo avión") }
        )
        val vm = GameViewModel(GameRepository(service, dao))

        runCurrent()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertFalse(state.isEndless)
        assertTrue(state.isOffline)
        assertEquals(10, state.questions.size)
        assertEquals(0, state.current)
        assertEquals(0, state.score)
        assertEquals(15, state.timeLeftSeconds)
    }

    @Test
    fun `correct answer awards base plus speed and streak bonus stops timer and waits for nextQuestion`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        runCurrent()

        // 3 seconds pass -> timeLeftSeconds = 12 -> speedBonus = 12/3 = 4, streak=1 -> streakBonus = 2 -> total = 16
        advanceTimeBy(3_000)
        runCurrent()
        assertEquals(12, vm.state.value.timeLeftSeconds)

        val firstQuestion = vm.state.value.questions[0]
        vm.answer(firstQuestion.correctIndex, "Manuel")

        assertEquals(16, vm.state.value.score)
        assertEquals(16, vm.state.value.lastPointsEarned)
        assertEquals(1, vm.state.value.correctCount)
        assertEquals(1, vm.state.value.currentStreak)
        assertEquals(firstQuestion.correctIndex, vm.state.value.selectedOption)
        assertTrue(vm.state.value.isAwaitingContinue)
        assertEquals(0, vm.state.value.current)

        // Timer must stay cancelled while reading educational card
        advanceTimeBy(20_000)
        runCurrent()
        assertFalse(vm.state.value.isTimeUp)
        assertEquals(12, vm.state.value.timeLeftSeconds)
        assertEquals(0, vm.state.value.current)

        // Explicit Continue advances to next question and resets timer to 15s
        vm.nextQuestion("Manuel")
        runCurrent()

        assertEquals(1, vm.state.value.current)
        assertNull(vm.state.value.selectedOption)
        assertFalse(vm.state.value.isAwaitingContinue)
        assertEquals(15, vm.state.value.timeLeftSeconds)
        assertEquals(0, vm.state.value.lastPointsEarned)
    }

    @Test
    fun `incorrect answer keeps score unchanged resets streak and waits for nextQuestion`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        runCurrent()

        val firstQuestion = vm.state.value.questions[0]
        val wrongIndex = (firstQuestion.correctIndex + 1) % firstQuestion.options.size
        vm.answer(wrongIndex, "Manuel")

        assertEquals(0, vm.state.value.score)
        assertEquals(0, vm.state.value.lastPointsEarned)
        assertEquals(0, vm.state.value.correctCount)
        assertEquals(wrongIndex, vm.state.value.selectedOption)

        vm.nextQuestion("Manuel")
        runCurrent()

        assertEquals(1, vm.state.value.current)
        assertNull(vm.state.value.selectedOption)
        assertFalse(vm.state.value.finished)
    }

    @Test
    fun `timer expiration at 0s sets isTimeUp resets streak and deducts life in endless mode`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })
        val vm = GameViewModel(
            repo = GameRepository(service, InMemoryQuestionDao()),
            initialMode = GameMode.RANKED_ENDLESS
        )
        runCurrent()

        // Answer Q1 correctly to build streak = 1
        val q1 = vm.state.value.questions[0]
        vm.answer(q1.correctIndex, "Manuel", "sub-1")
        assertEquals(1, vm.state.value.currentStreak)
        vm.nextQuestion("Manuel", "sub-1")
        runCurrent()

        // Let 15s expire on Q2
        advanceTimeBy(15_000)
        runCurrent()

        val state = vm.state.value
        assertTrue(state.isTimeUp)
        assertTrue(state.isAwaitingContinue)
        assertEquals(0, state.timeLeftSeconds)
        assertEquals(0, state.currentStreak)
        assertEquals(1, state.maxStreak)
        assertEquals(2, state.lives)
        assertEquals(0, state.lastPointsEarned)

        // Continue moves to Q3 with fresh 15s timer
        vm.nextQuestion("Manuel", "sub-1")
        runCurrent()
        assertFalse(vm.state.value.isTimeUp)
        assertEquals(15, vm.state.value.timeLeftSeconds)
        assertEquals(2, vm.state.value.current)
    }

    @Test
    fun `double tap while awaiting continue is ignored`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        runCurrent()

        val firstQuestion = vm.state.value.questions[0]
        val wrongIndex = (firstQuestion.correctIndex + 1) % firstQuestion.options.size

        vm.answer(firstQuestion.correctIndex, "Manuel")
        val scoreAfterFirst = vm.state.value.score
        vm.answer(firstQuestion.correctIndex, "Manuel")
        vm.answer(wrongIndex, "Manuel")

        assertEquals(scoreAfterFirst, vm.state.value.score)
        assertEquals(1, vm.state.value.correctCount)
        assertEquals(firstQuestion.correctIndex, vm.state.value.selectedOption)
    }

    @Test
    fun `classic mode finishes cleanly on last nextQuestion without submitting score to Global Ranking`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(2) })
        val vm = GameViewModel(
            repo = GameRepository(service, InMemoryQuestionDao()),
            initialCategory = "reciclaje",
            initialMode = GameMode.CLASSIC
        )
        runCurrent()

        val q1 = vm.state.value.questions[0]
        vm.answer(q1.correctIndex, "Manuel", "google-sub-1")
        vm.nextQuestion("Manuel", "google-sub-1")
        runCurrent()

        val q2 = vm.state.value.questions[1]
        val wrongIndex = (q2.correctIndex + 1) % q2.options.size
        vm.answer(wrongIndex, "Manuel", "google-sub-1")
        assertTrue(vm.state.value.isLastStep)
        vm.nextQuestion("Manuel", "google-sub-1")
        runCurrent()

        val state = vm.state.value
        assertTrue(state.finished)
        assertEquals(1, state.correctCount)
        assertTrue(service.postedScores.isEmpty())
    }

    @Test
    fun `ranked endless mode reshuffles infinitely and submits score on 3rd mistake`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })
        val vm = GameViewModel(
            repo = GameRepository(service, InMemoryQuestionDao()),
            initialCategory = "energia",
            initialMode = GameMode.RANKED_ENDLESS
        )
        runCurrent()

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
            vm.nextQuestion("Manuel", "google-sub-123")
            runCurrent()
        }

        assertFalse(vm.state.value.finished)
        assertEquals(4, vm.state.value.correctCount)
        assertEquals(4, vm.state.value.maxStreak)
        assertEquals(3, vm.state.value.lives)
        val expectedScore = vm.state.value.score
        assertTrue(expectedScore > 40)

        // 3 wrong answers exhaust lives and finish on nextQuestion
        repeat(3) { mistake ->
            val q = vm.state.value.questions[vm.state.value.current]
            val wrong = (q.correctIndex + 1) % q.options.size
            vm.answer(wrong, "Manuel", "google-sub-123")
            assertEquals(2 - mistake, vm.state.value.lives)
            vm.nextQuestion("Manuel", "google-sub-123")
            runCurrent()
        }
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.finished)
        assertTrue(state.scoreSynced)
        assertEquals(0, state.lives)
        assertEquals(expectedScore, state.score)
        assertEquals(4, state.correctCount)
        assertEquals(7, state.answeredCount)
        assertEquals(
            listOf(ScoreRequest(userName = "Manuel", points = expectedScore, userId = "google-sub-123")),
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
        runCurrent()

        repeat(3) {
            val q = vm.state.value.questions[vm.state.value.current]
            val wrong = (q.correctIndex + 1) % q.options.size
            vm.answer(wrong, "Manuel", "guest:manuel")
            vm.nextQuestion("Manuel", "guest:manuel")
            runCurrent()
        }
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.isOffline)
        assertTrue(state.finished)
        assertFalse(state.scoreSynced)
        assertEquals(0, state.lives)
        assertEquals(0, state.score)
    }

    @Test
    fun `loadGame resets score lives timer and finished state for a new round`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(1) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        runCurrent()

        val q = vm.state.value.questions[0]
        vm.answer(q.correctIndex, "Manuel")
        vm.nextQuestion("Manuel")
        runCurrent()
        assertTrue(vm.state.value.finished)
        assertTrue(vm.state.value.score > 0)

        vm.loadGame()
        runCurrent()

        val state = vm.state.value
        assertFalse(state.finished)
        assertFalse(state.isLoading)
        assertEquals(0, state.score)
        assertEquals(0, state.correctCount)
        assertEquals(0, state.current)
        assertEquals(3, state.lives)
        assertEquals(15, state.timeLeftSeconds)
    }

    @Test
    fun `fifty-fifty lifeline requires Sprout rank eliminates 2 wrong options and is single-use`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })

        val lockedVm = GameViewModel(
            repo = GameRepository(service, InMemoryQuestionDao()),
            initialMode = GameMode.RANKED_ENDLESS,
            initialPlayerXp = 50
        )
        runCurrent()
        assertFalse(lockedVm.state.value.fiftyFiftyUnlocked)
        lockedVm.useFiftyFifty()
        assertTrue(lockedVm.state.value.eliminatedOptionIndices.isEmpty())

        val unlockedVm = GameViewModel(
            repo = GameRepository(service, InMemoryQuestionDao()),
            initialMode = GameMode.RANKED_ENDLESS,
            initialPlayerXp = 100
        )
        runCurrent()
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

        // Answering and advancing clears eliminated options
        unlockedVm.answer(q.correctIndex, "Manuel", "sub-1")
        unlockedVm.nextQuestion("Manuel", "sub-1")
        runCurrent()
        assertTrue(unlockedVm.state.value.eliminatedOptionIndices.isEmpty())
        assertFalse(unlockedVm.state.value.canActivateFiftyFifty)
    }

    @Test
    fun `skip lifeline requires Green Guardian rank advances resets timer without losing lives`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(3) })
        val vm = GameViewModel(
            repo = GameRepository(service, InMemoryQuestionDao()),
            initialMode = GameMode.RANKED_ENDLESS,
            initialPlayerXp = 300
        )
        runCurrent()

        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(10, vm.state.value.timeLeftSeconds)

        assertTrue(vm.state.value.fiftyFiftyUnlocked)
        assertTrue(vm.state.value.skipUnlocked)
        val initialQuestionId = vm.state.value.questions[0].id

        vm.useSkip()
        runCurrent()

        assertTrue(vm.state.value.skipUsed)
        assertFalse(vm.state.value.canActivateSkip)
        assertEquals(3, vm.state.value.lives)
        assertEquals(1, vm.state.value.current)
        assertEquals(15, vm.state.value.timeLeftSeconds)
        assertNotEquals(initialQuestionId, vm.state.value.questions[vm.state.value.current].id)

        // Second skip does nothing
        vm.useSkip()
        assertEquals(1, vm.state.value.current)
    }

    @Test
    fun `tracks currentStreak and preserves maxStreak across mistakes`() = runTest {
        val service = FakeGameService(questionsProvider = { sampleQuestions(4) })
        val vm = GameViewModel(GameRepository(service, InMemoryQuestionDao()))
        runCurrent()

        repeat(2) {
            val q = vm.state.value.questions[vm.state.value.current]
            vm.answer(q.correctIndex, "Manuel")
            vm.nextQuestion("Manuel")
            runCurrent()
        }
        assertEquals(2, vm.state.value.currentStreak)
        assertEquals(2, vm.state.value.maxStreak)

        val q3 = vm.state.value.questions[vm.state.value.current]
        vm.answer((q3.correctIndex + 1) % q3.options.size, "Manuel")
        vm.nextQuestion("Manuel")
        runCurrent()
        assertEquals(0, vm.state.value.currentStreak)
        assertEquals(2, vm.state.value.maxStreak)

        val q4 = vm.state.value.questions[vm.state.value.current]
        vm.answer(q4.correctIndex, "Manuel")
        assertEquals(1, vm.state.value.currentStreak)
        assertEquals(2, vm.state.value.maxStreak)
    }

    @Test
    fun `calculateCorrectPoints caps streak bonus at 10 and applies speed bonus`() {
        assertEquals(10 + 5 + 2, GameViewModel.calculateCorrectPoints(15, 1))
        assertEquals(10 + 3 + 6, GameViewModel.calculateCorrectPoints(9, 3))
        assertEquals(10 + 0 + 10, GameViewModel.calculateCorrectPoints(0, 8))
    }
}
