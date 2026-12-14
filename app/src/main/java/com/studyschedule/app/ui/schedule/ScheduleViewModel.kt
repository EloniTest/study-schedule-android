package com.studyschedule.app.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studyschedule.app.data.repository.AuthRepository
import com.studyschedule.app.data.repository.ScheduleRepository
import com.studyschedule.app.data.remote.DraftConflictException
import com.studyschedule.app.domain.LocalCopyEditor
import com.studyschedule.app.domain.model.AssessmentEntry
import com.studyschedule.app.domain.model.AuthSession
import com.studyschedule.app.domain.model.LocalOverlay
import com.studyschedule.app.domain.model.PairEntry
import com.studyschedule.app.domain.model.PracticeEntry
import com.studyschedule.app.domain.model.ScheduleDocument
import com.studyschedule.app.domain.model.UserRole
import com.studyschedule.app.domain.toLocalDateOrNull
import com.studyschedule.app.core.notify.ReminderManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ScheduleUiState(
    val session: AuthSession? = null,
    val isEditor: Boolean = false,
    val initialLoading: Boolean = true,
    val viewerDocument: ScheduleDocument? = null,
    val publishedDocument: ScheduleDocument? = null,
    val publishedRevision: Int = 0,
    val draftDocument: ScheduleDocument? = null,
    val draftRevision: Int = 0,
    val draftLoaded: Boolean = false,
    val draftLoading: Boolean = false,
    val overlay: LocalOverlay = LocalOverlay(),
    val showPublishedPreview: Boolean = false,
    val syncing: Boolean = false,
    val saving: Boolean = false,
    val publishing: Boolean = false,
    val infoMessage: String? = null,
    val errorMessage: String? = null,
) {
    val isOwner: Boolean
        get() = session?.role == UserRole.OWNER

    val displayDocument: ScheduleDocument?
        get() = if (isEditor) {
            if (showPublishedPreview) publishedDocument else draftDocument
        } else {
            viewerDocument
        }

    /**
     * Редактировать можно зрителю (локальная копия), но не в режиме просмотра
     * опубликованного у администратора.
     */
    val canEdit: Boolean
        get() = if (isEditor) {
            draftLoaded && !showPublishedPreview
        } else {
            viewerDocument?.semesterStart?.isNotBlank() == true
        }

    val hasUnpublishedChanges: Boolean
        get() = isEditor && draftLoaded && draftRevision > publishedRevision

    val hasLocalChanges: Boolean
        get() = !overlay.isEmpty
}

class ScheduleViewModel(
    private val scheduleRepository: ScheduleRepository,
    private val authRepository: AuthRepository,
    private val reminderManager: ReminderManager,
) : ViewModel() {
    private val _state = MutableStateFlow(ScheduleUiState())
    val state: StateFlow<ScheduleUiState> = _state.asStateFlow()

    private val mutationMutex = Mutex()
    private var lastIdentity: Pair<String, UserRole>? = null

    val supabaseConfigured: Boolean
        get() = authRepository.isConfigured()

    init {
        viewModelScope.launch {
            scheduleRepository.effectiveSchedule.collect { document ->
                _state.update { it.copy(viewerDocument = document) }
            }
        }
        viewModelScope.launch {
            scheduleRepository.observePublishedRow().collect { row ->
                _state.update {
                    it.copy(
                        publishedDocument = row?.document,
                        publishedRevision = row?.revision ?: 0,
                    )
                }
            }
        }
        viewModelScope.launch {
            scheduleRepository.observeLocalOverlay().collect { overlay ->
                _state.update { it.copy(overlay = overlay) }
            }
        }
        viewModelScope.launch {
            authRepository.session.collect { session ->
                handleSession(session)
            }
        }
        viewModelScope.launch {
            syncPublishedInternal()
            _state.update { it.copy(initialLoading = false) }
        }
    }

    fun refreshPublished() {
        viewModelScope.launch {
            syncPublishedInternal()
        }
    }

    fun setShowPublishedPreview(preview: Boolean) {
        if (!_state.value.isEditor) return
        _state.update { it.copy(showPublishedPreview = preview) }
        if (preview) refreshPublished()
    }

    suspend fun savePair(entry: PairEntry, isNew: Boolean): Result<Unit> = mutationMutex.withLock {
        if (_state.value.isEditor) {
            if (_state.value.showPublishedPreview) {
                return@withLock Result.failure(IllegalStateException("Переключитесь на черновик"))
            }
            mutateDraft { document ->
                document.copy(pairs = upsert(document.pairs, entry, isNew) { it.id })
            }
        } else {
            mutateOverlay { overlay ->
                LocalCopyEditor.upsertPair(overlay, entry, isNew)
            }
        }
    }

    suspend fun deletePair(id: String): Result<Unit> = mutationMutex.withLock {
        if (_state.value.isEditor) {
            mutateDraft { document ->
                document.copy(pairs = document.pairs.filterNot { it.id == id })
            }
        } else {
            mutateOverlay { overlay ->
                LocalCopyEditor.deletePair(overlay, id)
            }
        }
    }

    suspend fun saveAssessment(entry: AssessmentEntry, isNew: Boolean): Result<Unit> =
        mutationMutex.withLock {
            if (_state.value.isEditor) {
                mutateDraft { document ->
                    document.copy(
                        assessments = upsert(document.assessments, entry, isNew) { it.id },
                    )
                }
            } else {
                mutateOverlay { overlay ->
                    LocalCopyEditor.upsertAssessment(overlay, entry, isNew)
                }
            }
        }

    suspend fun deleteAssessment(id: String): Result<Unit> = mutationMutex.withLock {
        if (_state.value.isEditor) {
            mutateDraft { document ->
                document.copy(assessments = document.assessments.filterNot { it.id == id })
            }
        } else {
            mutateOverlay { overlay ->
                LocalCopyEditor.deleteAssessment(overlay, id)
            }
        }
    }

    suspend fun savePractice(entry: PracticeEntry, isNew: Boolean): Result<Unit> =
        mutationMutex.withLock {
            if (_state.value.isEditor) {
                mutateDraft { document ->
                    document.copy(
                        practices = upsert(document.practices, entry, isNew) { it.id },
                    )
                }
            } else {
                mutateOverlay { overlay ->
                    LocalCopyEditor.upsertPractice(overlay, entry, isNew)
                }
            }
        }

    suspend fun deletePractice(id: String): Result<Unit> = mutationMutex.withLock {
        if (_state.value.isEditor) {
            mutateDraft { document ->
                document.copy(practices = document.practices.filterNot { it.id == id })
            }
        } else {
            mutateOverlay { overlay ->
                LocalCopyEditor.deletePractice(overlay, id)
            }
        }
    }

    suspend fun updateSemester(startDate: String, endDate: String?): Result<Unit> =
        mutationMutex.withLock {
            val start = startDate.toLocalDateOrNull()
                ?: return@withLock Result.failure(IllegalArgumentException("Укажите дату начала семестра"))
            val end = endDate?.trim()?.takeIf { it.isNotEmpty() }?.let {
                it.toLocalDateOrNull()
                    ?: return@withLock Result.failure(IllegalArgumentException("Дата окончания в формате ГГГГ-ММ-ДД"))
            }
            if (end != null && end < start) {
                return@withLock Result.failure(IllegalArgumentException("Семестр не может заканчиваться раньше начала"))
            }
            mutateDraft { document ->
                document.copy(
                    semesterStart = start.toString(),
                    semesterEnd = end?.toString(),
                )
            }
        }

    suspend fun publishDraft(): Result<Unit> = mutationMutex.withLock {
        if (!_state.value.isEditor) {
            return@withLock Result.failure(IllegalStateException("Нужно войти как владелец или администратор"))
        }
        if (!_state.value.draftLoaded) {
            return@withLock Result.failure(IllegalStateException("Черновик ещё не загружен"))
        }
        _state.update { it.copy(publishing = true) }
        val revision = _state.value.draftRevision
        val result = scheduleRepository.publish(revision)
        result.fold(
            onSuccess = { row ->
                _state.update {
                    it.copy(
                        publishing = false,
                        publishedDocument = row.document,
                        publishedRevision = row.revision,
                        showPublishedPreview = false,
                        infoMessage = "Расписание опубликовано",
                    )
                }
                reminderManager.refresh()
            },
            onFailure = { error ->
                _state.update {
                    it.copy(
                        publishing = false,
                        errorMessage = "Не удалось опубликовать: ${error.message ?: "ошибка"}",
                    )
                }
            },
        )
        result.map { Unit }
    }

    suspend fun resetLocalCopy(): Result<Unit> {
        return runCatching {
            scheduleRepository.resetOverlay()
            reminderManager.refresh()
        }
    }

    fun clearMessages() {
        _state.update { it.copy(infoMessage = null, errorMessage = null) }
    }

    private fun handleSession(session: AuthSession?) {
        val identity = session?.let { it.userId to it.role }
        _state.update { it.copy(session = session, isEditor = session != null) }
        if (identity == lastIdentity) return
        lastIdentity = identity
        if (session != null) {
            _state.update {
                it.copy(
                    draftDocument = null,
                    draftRevision = 0,
                    draftLoaded = false,
                    showPublishedPreview = false,
                )
            }
            viewModelScope.launch {
                loadDraftInternal()
                syncPublishedInternal()
                reminderManager.refresh()
            }
        } else {
            _state.update {
                it.copy(
                    draftDocument = null,
                    draftRevision = 0,
                    draftLoaded = false,
                    draftLoading = false,
                    showPublishedPreview = false,
                )
            }
            viewModelScope.launch { reminderManager.refresh() }
        }
    }

    private suspend fun loadDraftInternal() {
        _state.update { it.copy(draftLoading = true, draftLoaded = false) }
        val result = scheduleRepository.fetchDraft()
        result.fold(
            onSuccess = { row ->
                _state.update {
                    it.copy(
                        draftDocument = row.document,
                        draftRevision = row.revision,
                        draftLoaded = true,
                        draftLoading = false,
                    )
                }
            },
            onFailure = { error ->
                _state.update {
                    it.copy(
                        draftLoading = false,
                        draftLoaded = false,
                        errorMessage = "Не удалось загрузить черновик: ${error.message ?: "ошибка"}",
                    )
                }
            },
        )
    }

    private suspend fun syncPublishedInternal() {
        if (_state.value.syncing) return
        _state.update { it.copy(syncing = true) }
        val result = scheduleRepository.syncPublished()
        result.fold(
            onSuccess = {
                _state.update { it.copy(syncing = false) }
                reminderManager.refresh()
            },
            onFailure = { error ->
                _state.update {
                    it.copy(
                        syncing = false,
                        errorMessage = "Не удалось обновить расписание: ${error.message ?: "ошибка"}",
                    )
                }
            },
        )
    }

    private suspend fun mutateOverlay(
        transform: (LocalOverlay) -> LocalOverlay,
    ): Result<Unit> = runCatching {
        scheduleRepository.updateOverlay(transform)
        reminderManager.refresh()
    }

    private suspend fun mutateDraft(
        transform: (ScheduleDocument) -> ScheduleDocument,
    ): Result<Unit> {
        val snapshot = _state.value
        val document = snapshot.draftDocument
            ?: return Result.failure(IllegalStateException("Черновик ещё не загружен"))
        if (!snapshot.draftLoaded) {
            return Result.failure(IllegalStateException("Черновик ещё не загружен"))
        }
        _state.update { it.copy(saving = true, errorMessage = null) }
        val updated = transform(document)
        val result = scheduleRepository.saveDraft(updated, snapshot.draftRevision)
        result.fold(
            onSuccess = { row ->
                _state.update {
                    it.copy(
                        saving = false,
                        draftDocument = row.document,
                        draftRevision = row.revision,
                    )
                }
            },
            onFailure = { error ->
                _state.update { it.copy(saving = false) }
                if (error is DraftConflictException) {
                    loadDraftInternal()
                }
            },
        )
        return result.map { Unit }
    }

    private fun <T> upsert(
        list: List<T>,
        entry: T,
        isNew: Boolean,
        id: (T) -> String,
    ): List<T> {
        if (isNew) return list + entry
        val entryId = id(entry)
        return if (list.any { id(it) == entryId }) {
            list.map { if (id(it) == entryId) entry else it }
        } else {
            list + entry
        }
    }
}
