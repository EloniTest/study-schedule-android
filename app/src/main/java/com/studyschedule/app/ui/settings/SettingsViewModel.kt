package com.studyschedule.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studyschedule.app.core.notify.ReminderManager
import com.studyschedule.app.data.repository.AuthRepository
import com.studyschedule.app.data.repository.SettingsRepository
import com.studyschedule.app.domain.NotificationSettings
import com.studyschedule.app.domain.model.AuthSession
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
        val result = runCatching {
            settingsRepository.update(settings)
            reminderManager.refresh()
        }
        result.fold(
            onSuccess = { _state.update { it.copy(saving = false, message = "Настройки сохранены") } },
            onFailure = { error ->
                _state.update { it.copy(saving = false, error = error.message ?: "Не удалось сохранить") }
            },
        )
        return result
    }

    suspend fun signOut(): Result<Unit> = runCatching {
        authRepository.signOut()
        reminderManager.refresh()
    }.onFailure { error ->
        _state.update { it.copy(error = error.message ?: "Не удалось выйти") }
    }

    suspend fun changePassword(newPassword: String): Result<Unit> {
        _state.update { it.copy(saving = true, error = null, message = null) }
        val result = authRepository.changeOwnPassword(newPassword)
        result.fold(
            onSuccess = { _state.update { it.copy(saving = false, message = "Пароль изменён") } },
            onFailure = { error ->
                _state.update { it.copy(saving = false, error = error.message ?: "Не удалось сменить пароль") }
            },
        )
        return result
    }

    fun clearMessages() {
        _state.update { it.copy(error = null, message = null) }
    }
}

