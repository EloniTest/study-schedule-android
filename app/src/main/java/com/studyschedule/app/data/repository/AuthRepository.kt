package com.studyschedule.app.data.repository

import com.studyschedule.app.data.local.AuthSessionStore
import com.studyschedule.app.data.remote.AdminActionRequest
import com.studyschedule.app.data.remote.SupabaseApi
import com.studyschedule.app.domain.UserFacingException
import com.studyschedule.app.domain.model.AuthSession
import com.studyschedule.app.domain.model.USERNAME_REGEX
import com.studyschedule.app.domain.model.UserRole
import com.studyschedule.app.domain.model.normalizeUsername
import com.studyschedule.app.domain.model.toUserRoleOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant

class AuthRepository(
    private val api: SupabaseApi,
    private val store: AuthSessionStore,
) {
    private val refreshMutex = Mutex()
    private val _session = MutableStateFlow(store.load())

    val session: StateFlow<AuthSession?> = _session.asStateFlow()

    fun isConfigured(): Boolean = api.isConfigured

    suspend fun signIn(username: String, password: String): Result<AuthSession> {
        val normalized = normalizeUsername(username)
        if (!USERNAME_REGEX.matches(normalized)) {
            return Result.failure(
                UserFacingException(
                    "Логин должен содержать от 3 до 32 символов: латинские буквы, цифры, точку, дефис или подчёркивание.",
                ),
            )
        }
        if (password.length < 6) {
            return Result.failure(UserFacingException("Пароль должен быть не короче 6 символов."))
        }
        return runCatching {
            val response = api.signIn(normalized, password)
            val userId = response.user?.id
                ?: throw UserFacingException("Не удалось войти. Попробуйте ещё раз.")
            val profile = api.profile(response.accessToken, userId)
            val role = profile.role.toUserRoleOrNull()
                ?: throw UserFacingException("У этой учётной записи нет доступа к редактированию расписания.")
            val session = AuthSession(
                accessToken = response.accessToken,
                refreshToken = response.refreshToken.ifBlank {
                    throw UserFacingException("Не удалось войти. Попробуйте ещё раз.")
                },
                expiresAtEpochSeconds = Instant.now().epochSecond + response.expiresIn,
                userId = userId,
                username = profile.username,
                role = role,
            )
            store.save(session)
            _session.value = session
            session
        }
    }

    /**
     * Возвращает действующий access token. Если токен скоро истекает,
     * пытается обновить сессию. При любой ошибке обновления сессия сбрасывается:
     * зрительский режим продолжает работать без авторизации.
     */
    suspend fun accessToken(): String? {
        val current = _session.value ?: return null
        if (current.expiresAtEpochSeconds > Instant.now().epochSecond + 60) {
            return current.accessToken
        }
        return refreshMutex.withLock {
            val latest = _session.value ?: return@withLock null
            if (latest.expiresAtEpochSeconds > Instant.now().epochSecond + 60) {
                return@withLock latest.accessToken
            }
            runCatching {
                val refreshed = api.refresh(latest.refreshToken)
                val userId = refreshed.user?.id ?: latest.userId
                val profile = api.profile(refreshed.accessToken, userId)
                val role = profile.role.toUserRoleOrNull()
                    ?: throw UserFacingException("У этой учётной записи нет доступа к редактированию расписания.")
                val session = AuthSession(
                    accessToken = refreshed.accessToken,
                    refreshToken = refreshed.refreshToken.ifBlank { latest.refreshToken },
                    expiresAtEpochSeconds = Instant.now().epochSecond + refreshed.expiresIn,
                    userId = userId,
                    username = profile.username,
                    role = role,
                )
                store.save(session)
                _session.value = session
                session.accessToken
            }.getOrElse {
                clearSession()
                null
            }
        }
    }

    suspend fun signOut() {
        val current = _session.value
        if (current != null && api.isConfigured) {
            runCatching { api.logout(current.accessToken) }
        }
        clearSession()
    }

    suspend fun changeOwnPassword(newPassword: String): Result<Unit> {
        if (newPassword.length < 6) {
            return Result.failure(UserFacingException("Пароль должен быть не короче 6 символов."))
        }
        val token = accessToken()
            ?: return Result.failure(
                UserFacingException("Нужно войти заново. Войдите в аккаунт и повторите действие."),
            )
        return runCatching {
            api.adminAction(
                token,
                AdminActionRequest(
                    action = "change_password",
                    newPassword = newPassword,
                ),
            )
            Unit
        }
    }

    fun isOwner(): Boolean = _session.value?.role == UserRole.OWNER

    fun isAdminOrOwner(): Boolean = _session.value?.role in setOf(UserRole.OWNER, UserRole.ADMIN)

    private fun clearSession() {
        store.clear()
        _session.value = null
    }
}
