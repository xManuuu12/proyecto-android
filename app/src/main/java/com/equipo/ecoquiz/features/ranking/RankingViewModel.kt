package com.equipo.ecoquiz.features.ranking

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.equipo.ecoquiz.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class RankingUiState(
    val scores: List<Score> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    @StringRes val errorResId: Int? = null
) {
    val hasError: Boolean
        get() = errorResId != null || !error.isNullOrBlank()
}

class RankingViewModel(
    private val repository: RankingRepository
) : ViewModel() {
    private val _state = MutableStateFlow(RankingUiState())
    val state = _state.asStateFlow()

    private var refreshJob: Job? = null

    init {
        refresh()
    }

    fun refresh(force: Boolean = true) {
        if (!force && refreshJob?.isActive == true) return
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, errorResId = null) }
            repository.getTopScores()
                .onSuccess { list ->
                    _state.update {
                        it.copy(
                            scores = list,
                            isLoading = false,
                            error = null,
                            errorResId = null
                        )
                    }
                }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    val errorRes = when (err) {
                        is IOException -> R.string.ranking_network_error
                        else -> R.string.ranking_load_error
                    }
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = null,
                            errorResId = errorRes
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
