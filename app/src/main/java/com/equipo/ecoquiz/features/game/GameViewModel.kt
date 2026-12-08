package com.equipo.ecoquiz.features.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.equipo.ecoquiz.features.home.EcoRank
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GameMode {
    CLASSIC,
    RANKED_ENDLESS;

    companion object {
        fun fromNameOrDefault(name: String?): GameMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CLASSIC
    }
}

data class GameState(
    val mode: GameMode = GameMode.CLASSIC,
    val questions: List<Question> = emptyList(),
    val current: Int = 0,
    val answeredCount: Int = 0,
    val score: Int = 0,
    val lastPointsEarned: Int = 0,
    val correctCount: Int = 0,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val timeLeftSeconds: Int = QUESTION_TIME_SECONDS,
    val isTimeUp: Boolean = false,
    val lives: Int = MAX_LIVES,
    val maxLives: Int = MAX_LIVES,
    val selectedOption: Int? = null,
    val eliminatedOptionIndices: Set<Int> = emptySet(),
    val fiftyFiftyUnlocked: Boolean = false,
    val fiftyFiftyUsed: Boolean = false,
    val skipUnlocked: Boolean = false,
    val skipUsed: Boolean = false,
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val finished: Boolean = false,
    val scoreSynced: Boolean = true
) {
    val isEndless: Boolean
        get() = mode == GameMode.RANKED_ENDLESS

    val isAwaitingContinue: Boolean
        get() = selectedOption != null || isTimeUp

    val isLastStep: Boolean
        get() = if (isEndless) lives <= 0 else current + 1 >= questions.size

    val canActivateFiftyFifty: Boolean
        get() = isEndless && fiftyFiftyUnlocked && !fiftyFiftyUsed && !isAwaitingContinue && !finished

    val canActivateSkip: Boolean
        get() = isEndless && skipUnlocked && !skipUsed && !isAwaitingContinue && !finished

    companion object {
        const val MAX_LIVES = 3
        const val QUESTION_TIME_SECONDS = 15
    }
}

class GameViewModel(
    private val repo: GameRepository,
    private val initialCategory: String? = null,
    private val initialMode: GameMode = GameMode.CLASSIC,
    private val initialPlayerXp: Int = 0,
    private val seenTracker: SeenQuestionsTracker = InMemorySeenQuestionsTracker()
) : ViewModel() {
    private val _state = MutableStateFlow(GameState(mode = initialMode))
    val state = _state.asStateFlow()

    private var questionPool: List<Question> = emptyList()
    private var activeScopeKey: String = QuestionRotationSelector.scopeKey(initialCategory, initialMode)
    private var timerJob: Job? = null

    init {
        loadGame(initialCategory, initialMode, initialPlayerXp)
    }

    fun loadGame(
        category: String? = initialCategory,
        mode: GameMode = initialMode,
        playerXp: Int = initialPlayerXp
    ) {
        timerJob?.cancel()
        viewModelScope.launch {
            val unlock5050 = mode == GameMode.RANKED_ENDLESS && EcoRank.canUseFiftyFifty(playerXp)
            val unlockSkip = mode == GameMode.RANKED_ENDLESS && EcoRank.canUseSkip(playerXp)
            activeScopeKey = QuestionRotationSelector.scopeKey(category, mode)
            _state.value = GameState(
                mode = mode,
                fiftyFiftyUnlocked = unlock5050,
                skipUnlocked = unlockSkip,
                isLoading = true
            )
            val queryCategory = if (mode == GameMode.RANKED_ENDLESS) null else category
            val result = repo.getQuestions(queryCategory)
            questionPool = result.questions
            val deck = QuestionRotationSelector.selectDeck(
                pool = result.questions,
                tracker = seenTracker,
                scopeKey = activeScopeKey,
                limit = if (mode == GameMode.RANKED_ENDLESS) null else 10
            )
            _state.value = GameState(
                mode = mode,
                questions = deck,
                fiftyFiftyUnlocked = unlock5050,
                skipUnlocked = unlockSkip,
                isLoading = false,
                isOffline = result.isOffline,
                lives = GameState.MAX_LIVES,
                timeLeftSeconds = GameState.QUESTION_TIME_SECONDS
            )
            if (deck.isNotEmpty()) {
                startQuestionTimer()
            }
        }
    }

    fun useFiftyFifty() {
        val currentState = _state.value
        if (!currentState.canActivateFiftyFifty) return
        val question = currentState.questions.getOrNull(currentState.current) ?: return
        val wrongIndices = question.options.indices
            .filter { it != question.correctIndex }
            .shuffled()
            .take(2)
            .toSet()
        if (wrongIndices.isEmpty()) return

        _state.update {
            it.copy(
                eliminatedOptionIndices = wrongIndices,
                fiftyFiftyUsed = true
            )
        }
    }

    fun useSkip() {
        val currentState = _state.value
        if (!currentState.canActivateSkip) return
        val question = currentState.questions.getOrNull(currentState.current) ?: return

        timerJob?.cancel()
        val next = currentState.current + 1
        if (next >= currentState.questions.size) {
            val nextDeck = reshuffleAvoidingImmediateRepeat(questionPool, question.id)
            _state.update {
                it.copy(
                    questions = nextDeck,
                    current = 0,
                    selectedOption = null,
                    isTimeUp = false,
                    lastPointsEarned = 0,
                    timeLeftSeconds = GameState.QUESTION_TIME_SECONDS,
                    eliminatedOptionIndices = emptySet(),
                    skipUsed = true
                )
            }
        } else {
            _state.update {
                it.copy(
                    current = next,
                    selectedOption = null,
                    isTimeUp = false,
                    lastPointsEarned = 0,
                    timeLeftSeconds = GameState.QUESTION_TIME_SECONDS,
                    eliminatedOptionIndices = emptySet(),
                    skipUsed = true
                )
            }
        }
        startQuestionTimer()
    }

    fun answer(index: Int, userName: String = "", userId: String? = null) {
        val currentState = _state.value
        if (currentState.isAwaitingContinue || currentState.finished) return
        if (index in currentState.eliminatedOptionIndices) return

        val question = currentState.questions.getOrNull(currentState.current) ?: return
        timerJob?.cancel()
        seenTracker.markSeen(activeScopeKey, question.id)

        val isCorrect = index == question.correctIndex
        val newStreak = if (isCorrect) currentState.currentStreak + 1 else 0
        val newMaxStreak = maxOf(currentState.maxStreak, newStreak)
        val pointsEarned = if (isCorrect) {
            calculateCorrectPoints(currentState.timeLeftSeconds, newStreak)
        } else {
            0
        }
        val newScore = currentState.score + pointsEarned
        val newCorrectCount = if (isCorrect) currentState.correctCount + 1 else currentState.correctCount
        val newAnsweredCount = currentState.answeredCount + 1
        val newLives = if (currentState.isEndless && !isCorrect) {
            (currentState.lives - 1).coerceAtLeast(0)
        } else {
            currentState.lives
        }

        _state.update {
            it.copy(
                selectedOption = index,
                score = newScore,
                lastPointsEarned = pointsEarned,
                correctCount = newCorrectCount,
                currentStreak = newStreak,
                maxStreak = newMaxStreak,
                answeredCount = newAnsweredCount,
                lives = newLives
            )
        }
    }

    fun nextQuestion(userName: String, userId: String? = null) {
        val currentState = _state.value
        if (!currentState.isAwaitingContinue || currentState.finished) return
        val question = currentState.questions.getOrNull(currentState.current) ?: return
        timerJob?.cancel()

        if (currentState.isEndless) {
            if (currentState.lives <= 0) {
                viewModelScope.launch {
                    val synced = repo.sendScore(userName, currentState.score, userId)
                    _state.update {
                        it.copy(
                            selectedOption = null,
                            isTimeUp = false,
                            eliminatedOptionIndices = emptySet(),
                            finished = true,
                            scoreSynced = synced
                        )
                    }
                }
            } else {
                val next = currentState.current + 1
                if (next >= currentState.questions.size) {
                    val nextDeck = reshuffleAvoidingImmediateRepeat(questionPool, question.id)
                    _state.update {
                        it.copy(
                            questions = nextDeck,
                            current = 0,
                            selectedOption = null,
                            isTimeUp = false,
                            lastPointsEarned = 0,
                            timeLeftSeconds = GameState.QUESTION_TIME_SECONDS,
                            eliminatedOptionIndices = emptySet()
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            current = next,
                            selectedOption = null,
                            isTimeUp = false,
                            lastPointsEarned = 0,
                            timeLeftSeconds = GameState.QUESTION_TIME_SECONDS,
                            eliminatedOptionIndices = emptySet()
                        )
                    }
                }
                startQuestionTimer()
            }
        } else {
            val next = currentState.current + 1
            if (next >= currentState.questions.size) {
                _state.update {
                    it.copy(
                        selectedOption = null,
                        isTimeUp = false,
                        eliminatedOptionIndices = emptySet(),
                        finished = true,
                        scoreSynced = true
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        current = next,
                        selectedOption = null,
                        isTimeUp = false,
                        lastPointsEarned = 0,
                        timeLeftSeconds = GameState.QUESTION_TIME_SECONDS,
                        eliminatedOptionIndices = emptySet()
                    )
                }
                startQuestionTimer()
            }
        }
    }

    private fun startQuestionTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var remaining = GameState.QUESTION_TIME_SECONDS
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                val currentState = _state.value
                if (currentState.isAwaitingContinue || currentState.finished || currentState.isLoading) {
                    return@launch
                }
                if (remaining == 0) {
                    handleTimeUp()
                } else {
                    _state.update { it.copy(timeLeftSeconds = remaining) }
                }
            }
        }
    }

    private fun handleTimeUp() {
        val currentState = _state.value
        if (currentState.isAwaitingContinue || currentState.finished) return
        val question = currentState.questions.getOrNull(currentState.current) ?: return
        seenTracker.markSeen(activeScopeKey, question.id)
        val newLives = if (currentState.isEndless) {
            (currentState.lives - 1).coerceAtLeast(0)
        } else {
            currentState.lives
        }
        _state.update {
            it.copy(
                timeLeftSeconds = 0,
                isTimeUp = true,
                lastPointsEarned = 0,
                currentStreak = 0,
                answeredCount = currentState.answeredCount + 1,
                lives = newLives
            )
        }
    }

    private fun reshuffleAvoidingImmediateRepeat(
        pool: List<Question>,
        lastQuestionId: String
    ): List<Question> {
        if (pool.size <= 1) return pool
        val shuffled = pool.shuffled().toMutableList()
        if (shuffled.first().id == lastQuestionId) {
            val swapIndex = shuffled.indexOfFirst { it.id != lastQuestionId }
            if (swapIndex > 0) {
                val first = shuffled[0]
                shuffled[0] = shuffled[swapIndex]
                shuffled[swapIndex] = first
            }
        }
        return shuffled
    }

    companion object {
        fun calculateCorrectPoints(timeLeftSeconds: Int, streakAfterAnswer: Int): Int {
            val speedBonus = timeLeftSeconds.coerceAtLeast(0) / 3
            val streakBonus = minOf(streakAfterAnswer.coerceAtLeast(0) * 2, 10)
            return 10 + speedBonus + streakBonus
        }

        fun factory(
            repo: GameRepository,
            category: String? = null,
            mode: GameMode = GameMode.CLASSIC,
            playerXp: Int = 0,
            seenTracker: SeenQuestionsTracker = InMemorySeenQuestionsTracker()
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GameViewModel(repo, category, mode, playerXp, seenTracker) as T
                }
            }
    }
}
