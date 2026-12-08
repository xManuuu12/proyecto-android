package com.equipo.ecoquiz.features.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameState(
    val questions: List<Question> = emptyList(),
    val current: Int = 0,
    val score: Int = 0,
    val correctCount: Int = 0,
    val selectedOption: Int? = null,
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val finished: Boolean = false,
    val scoreSynced: Boolean = true
)

class GameViewModel(
    private val repo: GameRepository,
    private val initialCategory: String? = null
) : ViewModel() {
    private val _state = MutableStateFlow(GameState())
    val state = _state.asStateFlow()

    init {
        loadGame(initialCategory)
    }

    fun loadGame(category: String? = null) {
        viewModelScope.launch {
            _state.value = GameState(isLoading = true)
            val result = repo.getQuestions(category)
            _state.value = GameState(
                questions = result.questions.shuffled().take(10),
                isLoading = false,
                isOffline = result.isOffline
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

        _state.update {
            it.copy(
                selectedOption = index,
                score = newScore,
                correctCount = newCorrectCount
            )
        }

        viewModelScope.launch {
            delay(650)
            val next = currentState.current + 1
            if (next >= currentState.questions.size) {
                val synced = repo.sendScore(userName, newScore, userId)
                _state.update {
                    it.copy(
                        selectedOption = null,
                        finished = true,
                        scoreSynced = synced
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

    companion object {
        fun factory(
            repo: GameRepository,
            category: String? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GameViewModel(repo, category) as T
                }
            }
    }
}
