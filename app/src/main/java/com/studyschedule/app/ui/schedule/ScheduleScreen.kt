package com.studyschedule.app.ui.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.studyschedule.app.domain.RU_DATE_FORMAT
import com.studyschedule.app.domain.ScheduleCalendar
import com.studyschedule.app.domain.model.AssessmentEntry
import com.studyschedule.app.domain.model.AssessmentKind
import com.studyschedule.app.domain.model.LocalOverlay
import com.studyschedule.app.domain.model.PairEntry
import com.studyschedule.app.domain.model.PracticeEntry
import com.studyschedule.app.domain.model.ScheduleDocument
import com.studyschedule.app.domain.model.UserRole
import com.studyschedule.app.domain.model.WeekParity
import com.studyschedule.app.domain.toLocalDateOrNull
import com.studyschedule.app.ui.common.toUserMessage
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel,
    onLogin: () -> Unit,
    onSettings: () -> Unit,
    onAdmins: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var pairForm by remember { mutableStateOf<PairFormState?>(null) }
    var assessmentForm by remember { mutableStateOf<AssessmentFormState?>(null) }
    var practiceForm by remember { mutableStateOf<PracticeFormState?>(null) }
    var showSemesterDialog by remember { mutableStateOf(false) }
    var deleteRequest by remember { mutableStateOf<DeleteRequest?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.errorMessage, state.infoMessage) {
        val message = state.errorMessage ?: state.infoMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearMessages()
    }

    fun performDelete(request: DeleteRequest) {
        scope.launch {
            val result = when (request.type) {
                EntryType.PAIR -> viewModel.deletePair(request.id)
                EntryType.ASSESSMENT -> viewModel.deleteAssessment(request.id)
                EntryType.PRACTICE -> viewModel.deletePractice(request.id)
            }
            if (result.isFailure) {
                snackbarHostState.showSnackbar(
                    result.exceptionOrNull()?.toUserMessage(
                        "Не удалось удалить запись. Попробуйте ещё раз.",
                    ) ?: "Не удалось удалить запись. Попробуйте ещё раз.",
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Расписание") },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshPublished() },
                        enabled = !state.syncing,
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Обновить расписание")
                    }
                    if (state.isOwner) {
                        IconButton(onClick = onAdmins) {
                            Icon(Icons.Default.Group, contentDescription = "Администраторы")
                        }
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Настройки")
                    }
                    if (state.session == null) {
                        TextButton(onClick = onLogin) {
                            Text("Войти")
                        }
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                    label = {
                        Text(
                            "Пары",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                    },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null) },
                    label = {
                        Text(
                            "Зачёты и экзамены",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                    },
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Work, contentDescription = null) },
                    label = {
                        Text(
                            "Практика",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                        )
                    },
                )
            }
        },
        floatingActionButton = {
            if (state.canEdit) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            0 -> pairForm = newPairForm()
                            1 -> assessmentForm = newAssessmentForm()
                            else -> practiceForm = newPracticeForm()
                        }
                    },
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Добавить запись")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.isEditor) {
                EditorBar(
                    state = state,
                    onShowDraft = { viewModel.setShowPublishedPreview(false) },
                    onShowPublished = { viewModel.setShowPublishedPreview(true) },
                    onSemester = { showSemesterDialog = true },
                    onPublish = { scope.launch { viewModel.publishDraft() } },
                )
            } else if (state.hasLocalChanges) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Личная копия",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { showResetDialog = true }) {
                        Text("Сбросить")
                    }
                }
            }
            if (state.syncing || state.saving || state.publishing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            val document = if (state.isEditor || state.publishedRevision > 0) {
                state.displayDocument
            } else {
                null
            }
            if (document == null) {
                SchedulePlaceholder(
                    state = state,
                    loading = state.initialLoading || (state.isEditor && state.draftLoading),
                )
            } else {
                when (selectedTab) {
                    0 -> PairsTab(
                        document = document,
                        canEdit = state.canEdit,
                        overlay = state.overlay,
                        onEdit = { pairForm = PairFormState(it, isNew = false) },
                        onDelete = {
                            deleteRequest = DeleteRequest(
                                type = EntryType.PAIR,
                                id = it.id,
                                title = "${it.discipline} · ${it.lessonType}",
                            )
                        },
                    )
                    1 -> AssessmentsTab(
                        document = document,
                        canEdit = state.canEdit,
                        overlay = state.overlay,
                        onEdit = { assessmentForm = AssessmentFormState(it, isNew = false) },
                        onDelete = {
                            deleteRequest = DeleteRequest(
                                type = EntryType.ASSESSMENT,
                                id = it.id,
                                title = "${assessmentKindLabel(it.kind)} · ${it.discipline}",
                            )
                        },
                    )
                    else -> PracticesTab(
                        document = document,
                        canEdit = state.canEdit,
                        overlay = state.overlay,
                        onEdit = { practiceForm = PracticeFormState(it, isNew = false) },
                        onDelete = {
                            deleteRequest = DeleteRequest(
                                type = EntryType.PRACTICE,
                                id = it.id,
                                title = it.title,
                            )
                        },
                    )
                }
            }
        }
    }

    pairForm?.let { form ->
        PairFormDialog(
            state = form,
            onDismiss = { pairForm = null },
            onSave = { entry, allowConflict ->
                viewModel.savePair(entry, form.isNew, allowConflict)
            },
        )
    }
    assessmentForm?.let { form ->
        AssessmentFormDialog(
            state = form,
            onDismiss = { assessmentForm = null },
            onSave = { entry -> viewModel.saveAssessment(entry, form.isNew) },
        )
    }
    practiceForm?.let { form ->
        PracticeFormDialog(
            state = form,
            onDismiss = { practiceForm = null },
            onSave = { entry -> viewModel.savePractice(entry, form.isNew) },
        )
    }
    if (showSemesterDialog) {
        SemesterDialog(
            startDate = state.draftDocument?.semesterStart.orEmpty(),
            endDate = state.draftDocument?.semesterEnd,
            onDismiss = { showSemesterDialog = false },
            onSave = { start, end ->
                viewModel.updateSemester(start, end)
            },
        )
    }
    deleteRequest?.let { request ->
        AlertDialog(
            onDismissRequest = { deleteRequest = null },
            title = { Text("Удалить запись?") },
            text = { Text("Удалить «${request.title}»?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteRequest = null
                        performDelete(request)
                    },
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteRequest = null }) {
                    Text("Отмена")
                }
            },
        )
    }
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Сбросить личную копию?") },
            text = { Text("Локальные правки будут удалены. Опубликованное расписание не изменится.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        scope.launch {
                            val result = viewModel.resetLocalCopy()
                            if (result.isFailure) {
                                snackbarHostState.showSnackbar(
                                    result.exceptionOrNull()?.toUserMessage(
                                        "Не удалось сбросить личную копию. Попробуйте ещё раз.",
                                    ) ?: "Не удалось сбросить личную копию. Попробуйте ещё раз.",
                                )
                            }
                        }
                    },
                ) {
                    Text("Сбросить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Отмена")
                }
            },
        )
    }
}

@Composable
private fun EditorBar(
    state: ScheduleUiState,
    onShowDraft: () -> Unit,
    onShowPublished: () -> Unit,
    onSemester: () -> Unit,
    onPublish: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = !state.showPublishedPreview,
                onClick = onShowDraft,
                label = { Text("Черновик") },
            )
            FilterChip(
                selected = state.showPublishedPreview,
                onClick = onShowPublished,
                label = { Text("Опубликовано") },
            )
            Spacer(Modifier.weight(1f))
            if (!state.showPublishedPreview && state.draftLoaded) {
                TextButton(onClick = onSemester) {
                    Text("Семестр")
                }
            }
        }
        if (state.draftLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        } else if (state.draftLoaded && !state.showPublishedPreview) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.hasUnpublishedChanges) {
                        "Есть неопубликованные изменения"
                    } else {
                        "Черновик совпадает с опубликованным"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.hasUnpublishedChanges) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onPublish,
                    enabled = !state.publishing &&
                        state.hasUnpublishedChanges &&
                        state.draftDocument?.semesterStart?.isNotBlank() == true,
                ) {
                    Text("Опубликовать")
                }
            }
        }
    }
}

@Composable
private fun SchedulePlaceholder(
    state: ScheduleUiState,
    loading: Boolean,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            loading -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text(
                    "Загрузка расписания…",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
            state.isEditor -> Text(
                "Черновик ещё не загружен",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                textAlign = TextAlign.Center,
            )
            else -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            ) {
                Text(
                    "Расписание пока не опубликовано",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Владелец или администратор ещё не выложили расписание.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun PairsTab(
    document: ScheduleDocument,
    canEdit: Boolean,
    overlay: LocalOverlay,
    onEdit: (PairEntry) -> Unit,
    onDelete: (PairEntry) -> Unit,
) {
    val semesterStart = document.semesterStart.toLocalDateOrNull()
    if (semesterStart == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Дата начала семестра ещё не задана",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    val semesterEnd = document.semesterEnd?.toLocalDateOrNull()
    val today = remember { LocalDate.now(ScheduleCalendar.MOSCOW_ZONE) }
    val defaultWeekStart = remember(semesterStart) {
        ScheduleCalendar.mondayOf(if (today < semesterStart) semesterStart else today)
    }
    var selectedWeekStart by rememberSaveable { mutableStateOf<String?>(null) }
    val weekStart = selectedWeekStart?.toLocalDateOrNull() ?: defaultWeekStart
    val weekEnd = weekStart.plusDays(6)
    val parity = ScheduleCalendar.weekParity(semesterStart, weekStart)
    val locallyChangedIds = remember(overlay) {
        overlay.addedPairs.map { it.id }.toSet() +
            overlay.modifiedPairs.map { it.id }.toSet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        selectedWeekStart = weekStart.minusWeeks(1).toString()
                    },
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Предыдущая неделя")
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = parityLabel(parity),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${weekStart.format(RU_DATE_FORMAT)} – ${weekEnd.format(RU_DATE_FORMAT)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        selectedWeekStart = weekStart.plusWeeks(1).toString()
                    },
                ) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Следующая неделя")
                }
            }
        }
        items(7) { offset ->
            val date = weekStart.plusDays(offset.toLong())
            val dayPairs = document.pairs
                .filter {
                    ScheduleCalendar.isPairActiveOn(it, date, semesterStart, semesterEnd)
                }
                .sortedBy { it.startTime }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("ru")).replaceFirstChar { it.titlecase() }}" +
                        ", ${date.format(RU_DATE_FORMAT)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                )
                if (dayPairs.isEmpty()) {
                    Text(
                        text = "Нет пар",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    dayPairs.forEach { pair ->
                        PairCard(
                            entry = pair,
                            canEdit = canEdit,
                            locallyChanged = pair.id in locallyChangedIds,
                            onEdit = { onEdit(pair) },
                            onDelete = { onDelete(pair) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssessmentsTab(
    document: ScheduleDocument,
    canEdit: Boolean,
    overlay: LocalOverlay,
    onEdit: (AssessmentEntry) -> Unit,
    onDelete: (AssessmentEntry) -> Unit,
) {
    val assessments = document.assessments.sortedWith(
        compareBy<AssessmentEntry>({ it.date }, { it.time }),
    )
    val locallyChangedIds = remember(overlay) {
        overlay.addedAssessments.map { it.id }.toSet() +
            overlay.modifiedAssessments.map { it.id }.toSet()
    }
    if (assessments.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Зачётов и экзаменов пока нет",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(assessments, key = { it.id }) { entry ->
            AssessmentCard(
                entry = entry,
                canEdit = canEdit,
                locallyChanged = entry.id in locallyChangedIds,
                onEdit = { onEdit(entry) },
                onDelete = { onDelete(entry) },
            )
        }
    }
}

@Composable
private fun PracticesTab(
    document: ScheduleDocument,
    canEdit: Boolean,
    overlay: LocalOverlay,
    onEdit: (PracticeEntry) -> Unit,
    onDelete: (PracticeEntry) -> Unit,
) {
    val practices = document.practices.sortedBy { it.startDate }
    val locallyChangedIds = remember(overlay) {
        overlay.addedPractices.map { it.id }.toSet() +
            overlay.modifiedPractices.map { it.id }.toSet()
    }
    if (practices.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Практики пока нет",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(practices, key = { it.id }) { entry ->
            PracticeCard(
                entry = entry,
                canEdit = canEdit,
                locallyChanged = entry.id in locallyChangedIds,
                onEdit = { onEdit(entry) },
                onDelete = { onDelete(entry) },
            )
        }
    }
}

@Composable
private fun PairCard(
    entry: PairEntry,
    canEdit: Boolean,
    locallyChanged: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.discipline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = entry.lessonType,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${entry.startTime}–${entry.endTime} · каб. ${entry.room}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = entry.teacher,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (entry.weekParity != WeekParity.ALL) {
                    Text(
                        text = if (entry.weekParity == WeekParity.ODD) "только нечётные недели" else "только чётные недели",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (locallyChanged) {
                    Text(
                        text = "локальное изменение",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            if (canEdit) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Изменить пару")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить пару")
                }
            }
        }
    }
}

@Composable
private fun AssessmentCard(
    entry: AssessmentEntry,
    canEdit: Boolean,
    locallyChanged: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = assessmentKindLabel(entry.kind),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Text(
                    text = entry.discipline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${entry.date} в ${entry.time} · каб. ${entry.room}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = entry.teacher,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (locallyChanged) {
                    Text(
                        text = "локальное изменение",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            if (canEdit) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Изменить запись")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить запись")
                }
            }
        }
    }
}

@Composable
private fun PracticeCard(
    entry: PracticeEntry,
    canEdit: Boolean,
    locallyChanged: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                entry.discipline?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${entry.startDate} – ${entry.endDate}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "${entry.place} · ${entry.supervisor}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (locallyChanged) {
                    Text(
                        text = "локальное изменение",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            if (canEdit) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Изменить практику")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить практику")
                }
            }
        }
    }
}

private fun parityLabel(parity: WeekParity): String = when (parity) {
    WeekParity.ODD -> "Нечётная неделя"
    WeekParity.EVEN -> "Чётная неделя"
    WeekParity.ALL -> "Учебная неделя"
}

private fun assessmentKindLabel(kind: AssessmentKind): String = when (kind) {
    AssessmentKind.TEST -> "Зачёт"
    AssessmentKind.EXAM -> "Экзамен"
}
