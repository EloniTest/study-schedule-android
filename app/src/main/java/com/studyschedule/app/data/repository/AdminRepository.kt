package com.studyschedule.app.data.repository

import com.studyschedule.app.data.remote.AdminAccount
import com.studyschedule.app.data.remote.AdminActionRequest
import com.studyschedule.app.data.remote.AdminActionResponse
import com.studyschedule.app.data.remote.SupabaseApi
import com.studyschedule.app.domain.model.USERNAME_REGEX
import com.studyschedule.app.domain.model.normalizeUsername

class AdminRepository(
    private val api: SupabaseApi,
    private val auth: AuthRepository,
) {
    suspend fun list(): Result<List<AdminAccount>> =
        action(AdminActionRequest(action = "list"))
            .map { it.accounts }

    suspend fun create(username: String, password: String): Result<AdminAccount> {
        val normalized = normalizeUsername(username)
        if (!USERNAME_REGEX.matches(normalized)) {
            return Result.failure(
                IllegalArgumentException("Логин: 3–32 символа; латиница, цифры, _ - и точки между частями"),
            )
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Пароль должен быть не короче 6 символов"))
        }
        return action(
            AdminActionRequest(
                action = "create",
                username = normalized,
                password = password,
            ),
        ).map { it.account ?: error("Сервер не вернул созданного администратора") }
    }

    suspend fun delete(userId: String): Result<Unit> =
        action(AdminActionRequest(action = "delete", userId = userId))
            .map { Unit }

    suspend fun resetPassword(userId: String, newPassword: String): Result<Unit> {
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Пароль должен быть не короче 6 символов"))
        }
        return action(
            AdminActionRequest(
                action = "reset_password",
                userId = userId,
                newPassword = newPassword,
            ),
        ).map { Unit }
    }

    private suspend fun action(request: AdminActionRequest): Result<AdminActionResponse> =
        runCatching {
            val token = auth.accessToken()
                ?: error("Нужно войти как владелец")
            api.adminAction(token, request)
        }
}
