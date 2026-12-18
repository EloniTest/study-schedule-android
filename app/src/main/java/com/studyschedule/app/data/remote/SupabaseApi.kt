package com.studyschedule.app.data.remote

import com.studyschedule.app.BuildConfig
import com.studyschedule.app.domain.UserFacingException
import com.studyschedule.app.domain.model.DraftScheduleRow
import com.studyschedule.app.domain.model.PublishedScheduleRow
import com.studyschedule.app.domain.model.ScheduleDocument
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ApiException(
    val statusCode: Int,
    val serverMessage: String,
) : Exception(serverMessage)

class DraftConflictException : UserFacingException(
    "Расписание уже изменилось на другом устройстве. Закройте форму, откройте запись заново и повторите изменение.",
)

class SupabaseApi(
    private val baseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/'),
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    },
) {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 20_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 20_000
        }
    }

    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && anonKey.isNotBlank()

    suspend fun signIn(username: String, password: String): AuthTokenResponse {
        ensureConfigured()
        val response = client.post("$baseUrl/auth/v1/token") {
            parameter("grant_type", "password")
            header("apikey", anonKey)
            contentType(ContentType.Application.Json)
            setBody(PasswordAuthRequest(email = com.studyschedule.app.domain.model.authEmailFor(username), password = password))
        }
        response.requireSuccess()
        return response.body()
    }

    suspend fun refresh(refreshToken: String): AuthTokenResponse {
        ensureConfigured()
        val response = client.post("$baseUrl/auth/v1/token") {
            parameter("grant_type", "refresh_token")
            header("apikey", anonKey)
            contentType(ContentType.Application.Json)
            setBody(RefreshTokenRequest(refreshToken))
        }
        response.requireSuccess()
        return response.body()
    }

    suspend fun logout(accessToken: String) {
        ensureConfigured()
        val response = client.post("$baseUrl/auth/v1/logout") {
            header("apikey", anonKey)
            bearerAuth(accessToken)
        }
        response.requireSuccess()
    }

    suspend fun profile(accessToken: String, userId: String): ProfileDto {
        ensureConfigured()
        val response = client.get("$baseUrl/rest/v1/profiles") {
            header("apikey", anonKey)
            bearerAuth(accessToken)
            parameter("select", "id,username,role")
            parameter("id", "eq.$userId")
        }
        response.requireSuccess()
        return response.body<List<ProfileDto>>().firstOrNull()
            ?: throw ApiException(404, "Профиль пользователя не найден")
    }

    suspend fun fetchPublished(): PublishedScheduleRow {
        ensureConfigured()
        val response = client.get("$baseUrl/rest/v1/published_schedule") {
            header("apikey", anonKey)
            parameter("select", "document,revision,published_at")
            parameter("id", "eq.1")
        }
        response.requireSuccess()
        return response.body<List<PublishedScheduleRow>>().firstOrNull()
            ?: PublishedScheduleRow()
    }

    suspend fun fetchDraft(accessToken: String): DraftScheduleRow {
        ensureConfigured()
        val response = client.get("$baseUrl/rest/v1/draft_schedule") {
            header("apikey", anonKey)
            bearerAuth(accessToken)
            parameter("select", "document,revision,updated_at")
            parameter("id", "eq.1")
        }
        response.requireSuccess()
        return response.body<List<DraftScheduleRow>>().firstOrNull()
            ?: DraftScheduleRow()
    }

    suspend fun saveDraft(
        accessToken: String,
        document: ScheduleDocument,
        expectedRevision: Int,
    ): DraftScheduleRow {
        ensureConfigured()
        val response = client.patch("$baseUrl/rest/v1/draft_schedule") {
            header("apikey", anonKey)
            bearerAuth(accessToken)
            header("Prefer", "return=representation")
            contentType(ContentType.Application.Json)
            parameter("id", "eq.1")
            parameter("revision", "eq.$expectedRevision")
            setBody(DraftSchedulePatch(document = document, revision = expectedRevision + 1))
        }
        response.requireSuccess()
        return response.body<List<DraftScheduleRow>>().firstOrNull()
            ?: throw DraftConflictException()
    }

    suspend fun publish(
        accessToken: String,
        expectedRevision: Int,
    ): PublishedScheduleRow {
        ensureConfigured()
        val response = client.post("$baseUrl/functions/v1/publish-schedule") {
            header("apikey", anonKey)
            bearerAuth(accessToken)
            contentType(ContentType.Application.Json)
            setBody(PublishScheduleRequest(expectedRevision))
        }
        response.requireSuccess()
        return response.body()
    }

    suspend fun adminAction(
        accessToken: String,
        request: AdminActionRequest,
    ): AdminActionResponse {
        ensureConfigured()
        val response = client.post("$baseUrl/functions/v1/admin") {
            header("apikey", anonKey)
            bearerAuth(accessToken)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        response.requireSuccess()
        return response.body()
    }

    private fun ensureConfigured() {
        if (!isConfigured) {
            throw UserFacingException(
                "Сервис расписания временно недоступен. Попробуйте ещё раз чуть позже.",
            )
        }
    }

    private suspend fun HttpResponse.requireSuccess() {
        if (status.isSuccess()) return
        val raw = runCatching { bodyAsText() }.getOrDefault("")
        val message = runCatching {
            json.parseToJsonElement(raw).jsonObject["message"]?.jsonPrimitive?.content
        }.getOrNull() ?: raw.ifBlank { "HTTP ${status.value}" }
        throw ApiException(status.value, message)
    }
}
