package com.studyschedule.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studyschedule.app.core.notify.ReminderManager
import com.studyschedule.app.data.repository.AuthRepository
import com.studyschedule.app.data.repository.SettingsRepository
import com.studyschedule.app.domain.NotificationSettings
import com.studyschedule.app.domain.model.AuthSession
import com.studyschedule.app.ui.common.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: NotificationSettings = NotificationSettings(),
    val session: AuthSession? = null,
    val saving: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
    private val reminderManager: ReminderManager,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _state.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            authRepository.session.collect { session ->
                _state.update { it.copy(session = session) }
            }
        }
    }

    suspend fun save(settings: NotificationSettings): Result<Unit> {
        _state.update { it.copy(saving = true, error = null, message = null) }
        val saveResult = runCatching { settingsRepository.update(settings) }
        if (saveResult.isFailure) {
            _state.update {
                it.copy(
                    saving = false,
                    error = saveResult.exceptionOrNull()?.toUserMessage(
                        "Не удалось сохранить настройки. Попробуйте ещё раз.",
                    ),
                )
            }
            return saveResult
        }
        val remindersUpdated = runCatching { reminderManager.refresh() }.isSuccess
        _state.update {
            it.copy(
                saving = false,
                message = if (remindersUpdated) {
                    "Настройки сохранены"
                } else {
                    "Настройки сохранены, но напоминания не удалось обновить. Проверьте разрешения в настройках."
                },
            )
        }
        return Result.success(Unit)
    }

    suspend fun signOut(): Result<Unit> {
        _state.update { it.copy(error = null, message = null) }
        val authResult = runCatching { authRepository.signOut() }
        if (authResult.isFailure) {
            _state.update {
                it.copy(
                    error = authResult.exceptionOrNull()?.toUserMessage(
                        "Не удалось выйти из аккаунта. Попробуйте ещё раз.",
                    ),
                )
            }
            return authResult
        }
        if (runCatching { reminderManager.refresh() }.isFailure) {
            _state.update {
                it.copy(
                    message = "Вы вышли из аккаунта, но напоминания не удалось обновить. Проверьте разрешения в настройках.",
                )
            }
        }
        return Result.success(Unit)
    }

    suspend fun changePassword(newPassword: String): Result<Unit> {
        _state.update { it.copy(saving = true, error = null, message = null) }
        val result = authRepository.changeOwnPassword(newPassword)
        result.fold(
            onSuccess = { _state.update { it.copy(saving = false, message = "Пароль изменён") } },
            onFailure = { _state.update { it.copy(saving = false) } },
        )
        return result
    }

    fun clearMessages() {
        _state.update { it.copy(error = null, message = null) }
    }
}
