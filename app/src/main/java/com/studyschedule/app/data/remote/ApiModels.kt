package com.studyschedule.app.data.remote

import com.studyschedule.app.domain.model.ScheduleDocument
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PasswordAuthRequest(
    val email: String,
    val password: String,
)

@Serializable
data class RefreshTokenRequest(
    @SerialName("refresh_token")
    val refreshToken: String,
)

@Serializable
data class AuthUserDto(
    val id: String,
)

@Serializable
data class AuthTokenResponse(
    @SerialName("access_token")
    val accessToken: String,
    @SerialName("refresh_token")
    val refreshToken: String = "",
    @SerialName("expires_in")
    val expiresIn: Long = 3600,
    val user: AuthUserDto? = null,
)

@Serializable
data class ProfileDto(
    val id: String,
    val username: String,
    val role: String,
)

@Serializable
data class DraftSchedulePatch(
    val document: ScheduleDocument,
    val revision: Int,
)

@Serializable
data class PublishScheduleRequest(
    @SerialName("expected_revision")
    val expectedRevision: Int,
)

@Serializable
data class AdminAccount(
    val id: String,
    val username: String,
    val password: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
)

@Serializable
data class AdminActionRequest(
    val action: String,
    val username: String? = null,
    val password: String? = null,
    @SerialName("user_id")
    val userId: String? = null,
    @SerialName("new_password")
    val newPassword: String? = null,
)

@Serializable
data class AdminActionResponse(
    val accounts: List<AdminAccount> = emptyList(),
    val account: AdminAccount? = null,
    val message: String? = null,
)

