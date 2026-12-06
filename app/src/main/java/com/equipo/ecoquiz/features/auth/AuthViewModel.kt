package com.equipo.ecoquiz.features.auth

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.equipo.ecoquiz.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val user: User? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    @StringRes val errorResId: Int? = null
)

class AuthViewModel(
    private val repository: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state = _state.asStateFlow()

    fun signInWithGoogle(context: Context) {
        launchGoogleSignIn { repository.signInWithGoogle(context) }
    }

    internal fun launchGoogleSignIn(signIn: suspend () -> Result<User>) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, errorResId = null) }
            signIn()
                .onSuccess { user ->
                    _state.update {
                        it.copy(user = user, isLoading = false, error = null, errorResId = null)
                    }
                }
                .onFailure { err ->
                    when (err) {
                        is GoogleSignInCancelledException -> _state.update {
                            it.copy(isLoading = false, error = null, errorResId = null)
                        }
                        is GoogleNoCredentialException -> _state.update {
                            it.copy(
                                isLoading = false,
                                error = null,
                                errorResId = R.string.auth_google_no_credential
                            )
                        }
                        is GoogleSignInNotConfiguredException -> _state.update {
                            it.copy(
                                isLoading = false,
                                error = null,
                                errorResId = R.string.auth_google_not_configured
                            )
                        }
                        else -> {
                            val detail = err.localizedMessage?.takeIf { it.isNotBlank() }
                            _state.update {
                                it.copy(
                                    isLoading = false,
                                    error = detail,
                                    errorResId = if (detail == null) R.string.auth_google_error else null
                                )
                            }
                        }
                    }
                }
        }
    }

    fun signInAsGuest(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        _state.update {
            it.copy(
                user = User(id = "guest", name = trimmed),
                isLoading = false,
                error = null,
                errorResId = null
            )
        }
    }

    fun signOut() {
        _state.value = AuthUiState()
    }

    companion object {
        fun factory(repository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AuthViewModel(repository) as T
                }
            }
    }
}
