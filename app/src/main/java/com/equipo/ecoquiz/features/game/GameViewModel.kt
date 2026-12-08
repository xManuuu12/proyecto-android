package com.equipo.ecoquiz.features.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
    val correctCount: Int = 0,
    val lives: Int = MAX_LIVES,
    val maxLives: Int = MAX_LIVES,
    val selectedOption: Int? = null,
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val finished: Boolean = false,
    val scoreSynced: Boolean = true
) {
    val isEndless: Boolean
        get() = mode == GameMode.RANKED_ENDLESS

    companion object {
        const val MAX_LIVES = 3
    }
}

class GameViewModel(
    private val repo: GameRepository,
    private val initialCategory: String? = null,
    private val initialMode: GameMode = GameMode.CLASSIC
) : ViewModel() {
    private val _state = MutableStateFlow(GameState(mode = initialMode))
    val state = _state.asStateFlow()

    private var questionPool: List<Question> = emptyList()

    init {
        loadGame(initialCategory, initialMode)
    }

    fun loadGame(category: String? = initialCategory, mode: GameMode = initialMode) {
        viewModelScope.launch {
            _state.value = GameState(mode = mode, isLoading = true)
            val queryCategory = if (mode == GameMode.RANKED_ENDLESS) null else category
            val result = repo.getQuestions(queryCategory)
            questionPool = result.questions
            val deck = if (mode == GameMode.RANKED_ENDLESS) {
                result.questions.shuffled()
            } else {
                result.questions.shuffled().take(10)
            }
            _state.value = GameState(
                mode = mode,
                questions = deck,
                isLoading = false,
                isOffline = result.isOffline,
                lives = GameState.MAX_LIVES
            )
        }
    }

    fun answer(index: Int, userName: String, userId: String? = null) {
        val currentState = _state.value
        if (currentState.selectedOption != null || currentState.finished) return

        val question = currentState.questions.getOrNull(currentState.current) ?: return
        val isCorrect = index == question.correctIndex
        val newScore = if (isCorrect) currentState.score + 10 else currentState.score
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
                correctCount = newCorrectCount,
                answeredCount = newAnsweredCount,
                lives = newLives
            )
        }

        viewModelScope.launch {
            delay(650)
            if (currentState.isEndless) {
                if (newLives <= 0) {
                    val synced = repo.sendScore(userName, newScore, userId)
                    _state.update {
                        it.copy(
                            selectedOption = null,
                            finished = true,
                            scoreSynced = synced
                        )
                    }
                } else {
                    val next = currentState.current + 1
                    if (next >= currentState.questions.size) {
                        val nextDeck = reshuffleAvoidingImmediateRepeat(questionPool, question.id)
                        _state.update {
                            it.copy(
                                questions = nextDeck,
                                current = 0,
                                selectedOption = null
                            )
                        }
                    } else {
                        _state.update {
                            it.copy(
                                current = next,
                                selectedOption = null
                            )
                        }
                    }
                }
            } else {
                val next = currentState.current + 1
                if (next >= currentState.questions.size) {
                    _state.update {
                        it.copy(
                            selectedOption = null,
                            finished = true,
                            scoreSynced = true
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            current = next,
                            selectedOption = null
                        )
                    }
                }
            }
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
        fun factory(
            repo: GameRepository,
            category: String? = null,
            mode: GameMode = GameMode.CLASSIC
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GameViewModel(repo, category, mode) as T
                }
            }
    }
}
