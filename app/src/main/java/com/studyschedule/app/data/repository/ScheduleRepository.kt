package com.studyschedule.app.data.repository

import com.studyschedule.app.data.local.AppDatabase
import com.studyschedule.app.data.local.CachedScheduleEntity
import com.studyschedule.app.data.local.LocalOverlayEntity
import com.studyschedule.app.data.remote.SupabaseApi
import com.studyschedule.app.domain.ScheduleMerger
import com.studyschedule.app.domain.UserFacingException
import com.studyschedule.app.domain.model.DraftScheduleRow
import com.studyschedule.app.domain.model.LocalOverlay
import com.studyschedule.app.domain.model.PublishedScheduleRow
import com.studyschedule.app.domain.model.ScheduleDocument
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

class ScheduleRepository(
    private val api: SupabaseApi,
    private val auth: AuthRepository,
    private val database: AppDatabase,
    private val json: Json,
) {
    private val dao = database.scheduleDao()
    private val overlayMutex = Mutex()

    val effectiveSchedule: Flow<ScheduleDocument?> = combine(
        dao.observeCached(),
        dao.observeOverlay(),
    ) { cached, overlay ->
        cached ?: return@combine null
        val published = decodeDocument(cached.documentJson) ?: return@combine null
        ScheduleMerger.merge(published, decodeOverlay(overlay?.overlayJson))
    }

    fun observeCachedPublished(): Flow<ScheduleDocument?> =
        dao.observeCached().map { cached ->
            cached?.let { decodeDocument(it.documentJson) }
        }

    fun observePublishedRow(): Flow<PublishedScheduleRow?> =
        dao.observeCached().map { cached ->
            if (cached == null) {
                null
            } else {
                val document = decodeDocument(cached.documentJson) ?: return@map null
                PublishedScheduleRow(
                    document = document,
                    revision = cached.revision,
                    publishedAt = cached.publishedAt,
                )
            }
        }

    fun observeLocalOverlay(): Flow<LocalOverlay> =
        dao.observeOverlay().map { entity ->
            decodeOverlay(entity?.overlayJson)
        }

    suspend fun syncPublished(): Result<Unit> = runCatching {
        val remote = api.fetchPublished()
        savePublished(remote)
    }

    suspend fun getPublished(): ScheduleDocument? {
        val cached = dao.getCached() ?: return null
        return decodeDocument(cached.documentJson)
    }

    /**
     * Эффективное расписание для зрителя: опубликованное + личные правки.
     */
    suspend fun getEffective(): ScheduleDocument? {
        val published = getPublished() ?: return null
        return ScheduleMerger.merge(published, getOverlay())
    }

    suspend fun getOverlay(): LocalOverlay {
        return decodeOverlay(dao.getOverlay()?.overlayJson)
    }

    suspend fun updateOverlay(transform: (LocalOverlay) -> LocalOverlay) {
        overlayMutex.withLock {
            val updated = transform(getOverlay())
            dao.saveOverlay(
                LocalOverlayEntity(
                    overlayJson = json.encodeToString(LocalOverlay.serializer(), updated),
                ),
            )
        }
    }

    suspend fun resetOverlay() {
        overlayMutex.withLock {
            dao.clearOverlay()
        }
    }

    suspend fun fetchDraft(): Result<DraftScheduleRow> = runCatching {
        val token = requireToken()
        api.fetchDraft(token)
    }

    suspend fun saveDraft(
        document: ScheduleDocument,
        expectedRevision: Int,
    ): Result<DraftScheduleRow> = runCatching {
        val token = requireToken()
        api.saveDraft(token, document, expectedRevision)
    }

    suspend fun publish(expectedRevision: Int): Result<PublishedScheduleRow> = runCatching {
        val token = requireToken()
        val published = api.publish(token, expectedRevision)
        // Публикация на сервере уже состоялась. Сбой локального кэша не должен
        // превращать успешную публикацию в сообщение «Не удалось опубликовать».
        runCatching { savePublished(published) }
        published
    }

    private suspend fun requireToken(): String =
        auth.accessToken()
            ?: throw UserFacingException("Нужно войти заново. Войдите в аккаунт и повторите действие.")

    private suspend fun savePublished(row: PublishedScheduleRow) {
        val entity = CachedScheduleEntity(
            documentJson = json.encodeToString(ScheduleDocument.serializer(), row.document),
            revision = row.revision,
            publishedAt = row.publishedAt,
        )
        dao.saveCached(entity)
    }

    private fun decodeDocument(raw: String): ScheduleDocument? =
        runCatching { json.decodeFromString(ScheduleDocument.serializer(), raw) }.getOrNull()

    private fun decodeOverlay(raw: String?): LocalOverlay =
        raw?.let {
            runCatching { json.decodeFromString(LocalOverlay.serializer(), it) }.getOrNull()
        } ?: LocalOverlay()
}
