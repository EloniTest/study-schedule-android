package com.studyschedule.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studyschedule.app.data.repository.AuthRepository
import com.studyschedule.app.domain.model.AuthSession
import com.studyschedule.app.ui.common.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val session: AuthSession? = null,
    val loading: Boolean = false,
    val error: String? = null,
)

class AuthViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    val configured: Boolean
        get() = authRepository.isConfigured()

    init {
        viewModelScope.launch {
            authRepository.session.collect { session ->
                _state.update { it.copy(session = session) }
            }
        }
    }

    suspend fun signIn(username: String, password: String): Result<Unit> {
        _state.update { it.copy(loading = true, error = null) }
        val result = authRepository.signIn(username, password)
        result.fold(
            onSuccess = { _state.update { it.copy(loading = false) } },
            onFailure = { error ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = error.toUserMessage(
                            "Не удалось войти. Проверьте логин и пароль и попробуйте снова.",
                        ),
                    )
                }
            },
        )
        return result.map { Unit }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
