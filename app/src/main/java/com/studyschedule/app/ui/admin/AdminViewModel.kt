package com.studyschedule.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studyschedule.app.data.remote.AdminAccount
import com.studyschedule.app.data.repository.AdminRepository
import com.studyschedule.app.data.repository.AuthRepository
import com.studyschedule.app.domain.model.UserRole
import com.studyschedule.app.ui.common.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiState(
    val accounts: List<AdminAccount> = emptyList(),
    val isOwner: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

class AdminViewModel(
    private val adminRepository: AdminRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.session.collect { session ->
                val isOwner = session?.role == UserRole.OWNER
                _state.update { it.copy(isOwner = isOwner) }
                if (isOwner) refreshInternal() else _state.update {
                    it.copy(accounts = emptyList(), loading = false)
                }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { refreshInternal() }
    }

    suspend fun create(username: String, password: String): Result<Unit> {
        _state.update { it.copy(loading = true, error = null) }
        val result = adminRepository.create(username, password)
        result.fold(
            onSuccess = { account ->
                _state.update {
                    it.copy(
                        loading = false,
                        accounts = it.accounts.filterNot { old -> old.id == account.id } + account,
                        message = "Администратор создан",
                    )
                }
            },
            onFailure = { _state.update { it.copy(loading = false) } },
        )
        return result.map { Unit }
    }

    suspend fun delete(account: AdminAccount): Result<Unit> {
        _state.update { it.copy(loading = true, error = null) }
        val result = adminRepository.delete(account.id)
        result.fold(
            onSuccess = {
                _state.update {
                    it.copy(
                        loading = false,
                        accounts = it.accounts.filterNot { old -> old.id == account.id },
                        message = "Администратор удалён",
                    )
                }
            },
            onFailure = { error ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = error.toUserMessage(
                            "Не удалось удалить администратора. Попробуйте ещё раз.",
                        ),
                    )
                }
            },
        )
        return result
    }

    suspend fun resetPassword(account: AdminAccount, newPassword: String): Result<Unit> {
        _state.update { it.copy(loading = true, error = null) }
        val result = adminRepository.resetPassword(account.id, newPassword)
        result.fold(
            onSuccess = {
                _state.update {
                    it.copy(
                        loading = false,
                        message = "Пароль изменён",
                    )
                }
                refreshInternal()
            },
            onFailure = { _state.update { it.copy(loading = false) } },
        )
        return result
    }

    fun clearMessages() {
        _state.update { it.copy(error = null, message = null) }
    }

    private suspend fun refreshInternal() {
        _state.update { it.copy(loading = true, error = null) }
        val result = adminRepository.list()
        result.fold(
            onSuccess = { accounts ->
                _state.update { it.copy(loading = false, accounts = accounts) }
            },
            onFailure = { error ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = error.toUserMessage(
                            "Не удалось загрузить список администраторов. Проверьте подключение и повторите попытку.",
                        ),
                    )
                }
            },
        )
    }
}
