package com.studyschedule.app.data.remote

import com.studyschedule.app.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name")
    val tagName: String,
    @SerialName("html_url")
    val htmlUrl: String,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
)

class UpdateCheckException(
    val retryable: Boolean,
    cause: Throwable? = null,
) : Exception(cause)

/**
 * Публичный источник обновлений. Используется только GitHub Releases API,
 * без токенов и без доступа к приватным данным.
 */
class GitHubReleaseApi(
    private val owner: String = BuildConfig.GITHUB_OWNER,
    private val repository: String = BuildConfig.GITHUB_REPOSITORY,
) {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 15_000
        }
    }

    /**
     * Возвращает последний стабильный релиз или null, если релизов ещё нет.
     * При временной ошибке GitHub или сети выбрасывает [UpdateCheckException],
     * чтобы вызывающий код не считал неудачную попытку успешной проверкой.
     */
    suspend fun latestStableRelease(): GitHubReleaseDto? {
        if (owner.isBlank() || repository.isBlank()) return null
        val response = client.get("https://api.github.com/repos/$owner/$repository/releases/latest") {
            header("Accept", "application/vnd.github+json")
            header("User-Agent", "StudySchedule-Android/${BuildConfig.VERSION_NAME}")
        }
        if (response.status.value == 404) return null
        if (!response.status.isSuccess()) {
            throw UpdateCheckException(
                retryable = response.status.value == 429 || response.status.value >= 500,
            )
        }
        val release = response.body<GitHubReleaseDto>()
        return release.takeUnless { it.draft || it.prerelease }
    }
}
