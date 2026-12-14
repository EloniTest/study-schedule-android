package com.studyschedule.app.domain.model

enum class UserRole {
    OWNER,
    ADMIN,
}

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long,
    val userId: String,
    val username: String,
    val role: UserRole,
)

fun String.toUserRoleOrNull(): UserRole? = when (lowercase()) {
    "owner" -> UserRole.OWNER
    "admin" -> UserRole.ADMIN
    else -> null
}

/**
 * Логин администратора — не email. В Supabase Auth email используется только
 * как технический идентификатор, поэтому он детерминированно собирается из
 * логина. Те же правила должны быть в Edge Function.
 */
const val AUTH_EMAIL_DOMAIN = "schedule.local"
val USERNAME_REGEX = Regex("^(?=.{3,32}$)[a-z0-9_-]+(?:\\.[a-z0-9_-]+)*$")

fun normalizeUsername(username: String): String = username.trim().lowercase()

fun authEmailFor(username: String): String =
    "${normalizeUsername(username)}@$AUTH_EMAIL_DOMAIN"
