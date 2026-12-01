package com.equipo.ecoquiz.features.ranking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RankingUiState(
    val scores: List<Score> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

class RankingViewModel(
    private val repository: RankingRepository
) : ViewModel() {
    private val _state = MutableStateFlow(RankingUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            repository.getTopScores()
                .onSuccess { list ->
                    _state.update { it.copy(scores = list, isLoading = false, error = null) }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = err.localizedMessage ?: "No se pudo cargar el ranking"
                        )
                    }
                }
        }
    }

    companion object {
        fun factory(repository: RankingRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RankingViewModel(repository) as T
                }
            }
    }
}
