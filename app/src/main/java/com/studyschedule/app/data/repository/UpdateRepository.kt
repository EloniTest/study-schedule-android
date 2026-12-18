package com.studyschedule.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.studyschedule.app.BuildConfig
import com.studyschedule.app.data.remote.GitHubReleaseApi
import com.studyschedule.app.data.remote.UpdateCheckException
import com.studyschedule.app.domain.UpdateVersion
import com.studyschedule.app.domain.model.AvailableUpdate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.CancellationException

private val Context.updateDataStore by preferencesDataStore(name = "app_updates")

/**
 * Хранит последнюю успешную проверку и найденное обновление. Если сеть
 * недоступна, уже найденное обновление не теряется; следующая попытка
 * проверки выполняется не раньше чем через сутки.
 */
class UpdateRepository(
    context: Context,
    private val api: GitHubReleaseApi = GitHubReleaseApi(),
) {
    private val dataStore = context.applicationContext.updateDataStore

    val pendingUpdate: Flow<AvailableUpdate?> = dataStore.data.map(::pendingFrom)

    suspend fun checkIfDue(nowMillis: Long = System.currentTimeMillis()): AvailableUpdate? {
        val prefs = dataStore.data.first()
        val lastCheck = prefs[KEY_LAST_CHECK]
        var pending = pendingFrom(prefs)
        val due = lastCheck == null ||
            nowMillis < lastCheck ||
            nowMillis - lastCheck >= CHECK_INTERVAL_MS
        if (!due) return pending

        val release = try {
            api.latestStableRelease()
        } catch (error: UpdateCheckException) {
            if (error.retryable) throw error
            // GitHub ответил окончательно (например, 403): не повторяем запрос
            // при каждом запуске, но и не выдаём это за найденное обновление.
            dataStore.edit { it[KEY_LAST_CHECK] = nowMillis }
            return pending
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            throw UpdateCheckException(retryable = true, cause = error)
        }
        dataStore.edit { stored ->
            stored[KEY_LAST_CHECK] = nowMillis
            if (release == null) {
                stored.remove(KEY_PENDING_TAG)
                stored.remove(KEY_PENDING_URL)
                pending = null
                return@edit
            }

            val releaseUrl = release.htmlUrl
            if (UpdateVersion.isNewer(release.tagName, BuildConfig.VERSION_NAME) &&
                isAllowedReleaseUrl(releaseUrl)
            ) {
                val version = UpdateVersion.displayVersion(release.tagName)
                stored[KEY_PENDING_TAG] = release.tagName
                stored[KEY_PENDING_URL] = releaseUrl
                pending = AvailableUpdate(versionName = version, releaseUrl = releaseUrl)
            } else {
                stored.remove(KEY_PENDING_TAG)
                stored.remove(KEY_PENDING_URL)
                pending = null
            }
        }
        return pending
    }

    private fun pendingFrom(prefs: androidx.datastore.preferences.core.Preferences): AvailableUpdate? {
        val tag = prefs[KEY_PENDING_TAG] ?: return null
        val url = prefs[KEY_PENDING_URL] ?: return null
        if (!UpdateVersion.isNewer(tag, BuildConfig.VERSION_NAME)) return null
        if (!isAllowedReleaseUrl(url)) return null
        return AvailableUpdate(
            versionName = UpdateVersion.displayVersion(tag),
            releaseUrl = url,
        )
    }

    private fun isAllowedReleaseUrl(url: String): Boolean =
        url.startsWith("https://github.com/")

    private companion object {
        const val CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
        val KEY_LAST_CHECK = longPreferencesKey("last_check_ms")
        val KEY_PENDING_TAG = stringPreferencesKey("pending_tag")
        val KEY_PENDING_URL = stringPreferencesKey("pending_url")
    }
}
