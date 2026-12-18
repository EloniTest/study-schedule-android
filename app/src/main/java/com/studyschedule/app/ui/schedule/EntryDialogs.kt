package com.studyschedule.app.ui.schedule

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.studyschedule.app.domain.ScheduleCalendar
import com.studyschedule.app.domain.ScheduleValidator
import com.studyschedule.app.domain.model.AssessmentEntry
import com.studyschedule.app.domain.model.AssessmentKind
import com.studyschedule.app.domain.model.LessonType
import com.studyschedule.app.domain.model.PairEntry
import com.studyschedule.app.domain.model.PracticeEntry
import com.studyschedule.app.domain.model.WeekParity
import com.studyschedule.app.domain.toLocalDateOrNull
import com.studyschedule.app.ui.components.DateField
import com.studyschedule.app.ui.components.SelectionField
import com.studyschedule.app.ui.components.TimeField
import com.studyschedule.app.ui.common.toUserMessage
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class PairFormState(val entry: PairEntry, val isNew: Boolean)
data class AssessmentFormState(val entry: AssessmentEntry, val isNew: Boolean)
data class PracticeFormState(val entry: PracticeEntry, val isNew: Boolean)
private data class PendingPairConflict(val entry: PairEntry, val existing: PairEntry)

fun newPairForm(): PairFormState {
    val today = LocalDate.now(ScheduleCalendar.MOSCOW_ZONE)
    return PairFormState(
        entry = PairEntry(
            id = UUID.randomUUID().toString(),
            discipline = "",
            lessonType = "",
            dayOfWeek = today.dayOfWeek.value,
            startTime = "09:00",
            endTime = "10:30",
            room = "",
            teacher = "",
            weekParity = WeekParity.ALL,
            notifyEnabled = true,
        ),
        isNew = true,
    )
}

fun newAssessmentForm(): AssessmentFormState {
    val today = LocalDate.now(ScheduleCalendar.MOSCOW_ZONE)
    return AssessmentFormState(
        entry = AssessmentEntry(
            id = UUID.randomUUID().toString(),
            kind = AssessmentKind.TEST,
            discipline = "",
            date = today.toString(),
            time = "09:00",
            room = "",
            teacher = "",
            notifyEnabled = true,
        ),
        isNew = true,
    )
}

fun newPracticeForm(): PracticeFormState {
    val today = LocalDate.now(ScheduleCalendar.MOSCOW_ZONE)
    return PracticeFormState(
        entry = PracticeEntry(
            id = UUID.randomUUID().toString(),
            title = "",
            discipline = null,
            startDate = today.toString(),
            endDate = today.toString(),
            place = "",
            supervisor = "",
            notifyEnabled = true,
        ),
        isNew = true,
    )
}

@Composable
fun FullScreenFormDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    saving: Boolean,
    error: String?,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, enabled = !saving) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть")
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    content()
                    if (error != null) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss, enabled = !saving) {
                        Text("Отмена")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onSave, enabled = !saving) {
                        if (saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Сохранить")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PairFormDialog(
    state: PairFormState,
    onDismiss: () -> Unit,
    onSave: suspend (PairEntry, Boolean) -> PairSaveOutcome,
) {
    val initial = state.entry
    var discipline by remember(initial.id) { mutableStateOf(initial.discipline) }
    var lessonType by remember(initial.id) { mutableStateOf(initial.lessonType) }
    var dayOfWeek by remember(initial.id) { mutableStateOf(initial.dayOfWeek) }
    var startTime by remember(initial.id) { mutableStateOf(initial.startTime) }
    var endTime by remember(initial.id) { mutableStateOf(initial.endTime) }
    var room by remember(initial.id) { mutableStateOf(initial.room) }
    var teacher by remember(initial.id) { mutableStateOf(initial.teacher) }
    var parity by remember(initial.id) { mutableStateOf(initial.weekParity) }
    var notify by remember(initial.id) { mutableStateOf(initial.notifyEnabled) }
    var saving by remember(initial.id) { mutableStateOf(false) }
    var error by remember(initial.id) { mutableStateOf<String?>(null) }
    var showLessonTypePicker by remember(initial.id) { mutableStateOf(false) }
    var pendingConflict by remember(initial.id) { mutableStateOf<PendingPairConflict?>(null) }
    val scope = rememberCoroutineScope()

    fun submit(entry: PairEntry, allowConflict: Boolean) {
        scope.launch {
            saving = true
            error = null
            val outcome = onSave(entry, allowConflict)
            saving = false
            when (outcome) {
                PairSaveOutcome.Saved -> onDismiss()
                is PairSaveOutcome.Conflict -> {
                    pendingConflict = PendingPairConflict(
                        entry = entry,
                        existing = outcome.existing,
                    )
                }
                is PairSaveOutcome.Failed -> {
                    error = outcome.error.toUserMessage(
                        "Не удалось сохранить пару. Проверьте подключение и попробуйте ещё раз.",
                    )
                }
            }
        }
    }

    FullScreenFormDialog(
        title = if (state.isNew) "Новая пара" else "Изменить пару",
        onDismiss = onDismiss,
        onSave = {
            val entry = initial.copy(
                discipline = discipline.trim(),
                lessonType = lessonType.trim(),
                dayOfWeek = dayOfWeek,
                startTime = startTime,
                endTime = endTime,
                room = room.trim(),
                teacher = teacher.trim(),
                weekParity = parity,
                notifyEnabled = notify,
            )
            val validation = ScheduleValidator.validatePair(entry)
            if (validation != null) {
                error = validation
            } else {
                submit(entry, allowConflict = false)
            }
        },
        saving = saving,
        error = error,
    ) {
        OutlinedTextField(
            value = discipline,
            onValueChange = { discipline = it },
            label = { Text("Дисциплина") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
        )
        SelectionField(
            label = "Вид занятия",
            value = lessonType,
            placeholder = "Выберите вид занятия",
            onClick = { showLessonTypePicker = true },
            enabled = !saving,
        )
        Text("День недели", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val labels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
            labels.forEachIndexed { index, label ->
                FilterChip(
                    selected = dayOfWeek == index + 1,
                    onClick = { dayOfWeek = index + 1 },
                    enabled = !saving,
                    label = { Text(label) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TimeField(
                label = "Начало",
                value = startTime,
                onValueChange = { startTime = it },
                modifier = Modifier.weight(1f),
                enabled = !saving,
            )
            TimeField(
                label = "Конец",
                value = endTime,
                onValueChange = { endTime = it },
                modifier = Modifier.weight(1f),
                enabled = !saving,
            )
        }
        OutlinedTextField(
            value = room,
            onValueChange = { room = it },
            label = { Text("Кабинет") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
        )
        OutlinedTextField(
            value = teacher,
            onValueChange = { teacher = it },
            label = { Text("Преподаватель") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
        )
        Text("Недели", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = parity == WeekParity.ALL,
                onClick = { parity = WeekParity.ALL },
                enabled = !saving,
                label = { Text("Каждую неделю") },
            )
            FilterChip(
                selected = parity == WeekParity.ODD,
                onClick = { parity = WeekParity.ODD },
                enabled = !saving,
                label = { Text("Только нечётные") },
            )
            FilterChip(
                selected = parity == WeekParity.EVEN,
                onClick = { parity = WeekParity.EVEN },
                enabled = !saving,
                label = { Text("Только чётные") },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Уведомления по этой паре",
                modifier = Modifier.weight(1f),
            )
            Switch(checked = notify, onCheckedChange = { notify = it }, enabled = !saving)
        }
    }

    if (showLessonTypePicker) {
        LessonTypePickerDialog(
            current = lessonType,
            onDismiss = { showLessonTypePicker = false },
            onSelect = {
                lessonType = it
                error = null
                showLessonTypePicker = false
            },
        )
    }

    pendingConflict?.let { conflict ->
        AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
            ),
            title = { Text("Пересечение пар") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (state.isNew) {
                            "Новая пара пересекается с уже сохранённой:"
                        } else {
                            "Изменённая пара пересекается с уже сохранённой:"
                        },
                    )
                    Text(
                        text = "${conflict.existing.discipline} · ${conflict.existing.lessonType}\n" +
                            "${conflict.existing.startTime}–${conflict.existing.endTime}, " +
                            "каб. ${conflict.existing.room}",
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Если продолжить, будут сохранены обе пары. " +
                            "Если откатить изменения, эта пара не сохранится.",
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val entry = conflict.entry
                        pendingConflict = null
                        submit(entry, allowConflict = true)
                    },
                ) {
                    Text("Продолжить")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingConflict = null
                        error = null
                    },
                ) {
                    Text("Откатить изменения")
                }
            },
        )
    }
}

@Composable
private fun LessonTypePickerDialog(
    current: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    var selected by remember(current) {
        mutableStateOf(current.takeIf { it in LessonType.choices })
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Вид занятия") },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                LessonType.choices.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected == option,
                                onClick = { selected = option },
                                role = Role.RadioButton,
                            )
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected == option,
                            onClick = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(option, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { selected?.let(onSelect) },
                enabled = selected != null,
            ) {
                Text("Выбрать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        },
    )
}

@Composable
fun AssessmentFormDialog(
    state: AssessmentFormState,
    onDismiss: () -> Unit,
    onSave: suspend (AssessmentEntry) -> Result<Unit>,
) {
    val initial = state.entry
    var kind by remember(initial.id) { mutableStateOf(initial.kind) }
    var discipline by remember(initial.id) { mutableStateOf(initial.discipline) }
    var date by remember(initial.id) { mutableStateOf(initial.date) }
    var time by remember(initial.id) { mutableStateOf(initial.time) }
    var room by remember(initial.id) { mutableStateOf(initial.room) }
    var teacher by remember(initial.id) { mutableStateOf(initial.teacher) }
    var notify by remember(initial.id) { mutableStateOf(initial.notifyEnabled) }
    var saving by remember(initial.id) { mutableStateOf(false) }
    var error by remember(initial.id) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    FullScreenFormDialog(
        title = if (state.isNew) "Новый зачёт или экзамен" else "Изменить зачёт или экзамен",
        onDismiss = onDismiss,
        onSave = {
            val entry = initial.copy(
                kind = kind,
                discipline = discipline.trim(),
                date = date,
                time = time,
                room = room.trim(),
                teacher = teacher.trim(),
                notifyEnabled = notify,
            )
            val validation = ScheduleValidator.validateAssessment(entry)
            if (validation != null) {
                error = validation
            } else {
                scope.launch {
                    saving = true
                    val result = onSave(entry)
                    saving = false
                    if (result.isSuccess) onDismiss() else {
                        error = result.exceptionOrNull()?.toUserMessage(
                            "Не удалось сохранить запись. Проверьте подключение и попробуйте ещё раз.",
                        ) ?: "Не удалось сохранить запись. Попробуйте ещё раз."
                    }
                }
            }
        },
        saving = saving,
        error = error,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = kind == AssessmentKind.TEST,
                onClick = { kind = AssessmentKind.TEST },
                enabled = !saving,
                label = { Text("Зачёт") },
            )
            FilterChip(
                selected = kind == AssessmentKind.EXAM,
                onClick = { kind = AssessmentKind.EXAM },
                enabled = !saving,
                label = { Text("Экзамен") },
            )
        }
        OutlinedTextField(
            value = discipline,
            onValueChange = { discipline = it },
            label = { Text("Дисциплина") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DateField(
                label = "Дата",
                value = date,
                onValueChange = { date = it },
                modifier = Modifier.weight(1f),
                enabled = !saving,
            )
            TimeField(
                label = "Время",
                value = time,
                onValueChange = { time = it },
                modifier = Modifier.weight(1f),
                enabled = !saving,
            )
        }
        OutlinedTextField(
            value = room,
            onValueChange = { room = it },
            label = { Text("Кабинет") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
        )
        OutlinedTextField(
            value = teacher,
            onValueChange = { teacher = it },
            label = { Text("Преподаватель") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Уведомления по этой записи",
                modifier = Modifier.weight(1f),
            )
            Switch(checked = notify, onCheckedChange = { notify = it }, enabled = !saving)
        }
    }
}

@Composable
fun PracticeFormDialog(
    state: PracticeFormState,
    onDismiss: () -> Unit,
    onSave: suspend (PracticeEntry) -> Result<Unit>,
) {
    val initial = state.entry
    var title by remember(initial.id) { mutableStateOf(initial.title) }
    var discipline by remember(initial.id) { mutableStateOf(initial.discipline.orEmpty()) }
    var startDate by remember(initial.id) { mutableStateOf(initial.startDate) }
    var endDate by remember(initial.id) { mutableStateOf(initial.endDate) }
    var place by remember(initial.id) { mutableStateOf(initial.place) }
    var supervisor by remember(initial.id) { mutableStateOf(initial.supervisor) }
    var notify by remember(initial.id) { mutableStateOf(initial.notifyEnabled) }
    var saving by remember(initial.id) { mutableStateOf(false) }
    var error by remember(initial.id) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    FullScreenFormDialog(
        title = if (state.isNew) "Новая практика" else "Изменить практику",
        onDismiss = onDismiss,
        onSave = {
            val entry = initial.copy(
                title = title.trim(),
                discipline = discipline.trim().takeIf { it.isNotEmpty() },
                startDate = startDate,
                endDate = endDate,
                place = place.trim(),
                supervisor = supervisor.trim(),
                notifyEnabled = notify,
            )
            val validation = ScheduleValidator.validatePractice(entry)
            if (validation != null) {
                error = validation
            } else {
                scope.launch {
                    saving = true
                    val result = onSave(entry)
                    saving = false
                    if (result.isSuccess) onDismiss() else {
                        error = result.exceptionOrNull()?.toUserMessage(
                            "Не удалось сохранить практику. Проверьте подключение и попробуйте ещё раз.",
                        ) ?: "Не удалось сохранить практику. Попробуйте ещё раз."
                    }
                }
            }
        },
        saving = saving,
        error = error,
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Название практики") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
        )
        OutlinedTextField(
            value = discipline,
            onValueChange = { discipline = it },
            label = { Text("Дисциплина (необязательно)") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DateField(
                label = "Дата начала",
                value = startDate,
                onValueChange = { startDate = it },
                modifier = Modifier.weight(1f),
                enabled = !saving,
            )
            DateField(
                label = "Дата окончания",
                value = endDate,
                onValueChange = { endDate = it },
                modifier = Modifier.weight(1f),
                enabled = !saving,
            )
        }
        OutlinedTextField(
            value = place,
            onValueChange = { place = it },
            label = { Text("Место") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
        )
        OutlinedTextField(
            value = supervisor,
            onValueChange = { supervisor = it },
            label = { Text("Руководитель") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Уведомление перед началом практики",
                modifier = Modifier.weight(1f),
            )
            Switch(checked = notify, onCheckedChange = { notify = it }, enabled = !saving)
        }
    }
}

@Composable
fun SemesterDialog(
    startDate: String,
    endDate: String?,
    onDismiss: () -> Unit,
    onSave: suspend (start: String, end: String?) -> Result<Unit>,
) {
    var start by remember { mutableStateOf(startDate) }
    var end by remember { mutableStateOf(endDate.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    FullScreenFormDialog(
        title = "Семестр",
        onDismiss = onDismiss,
        onSave = {
            val startLocal = start.toLocalDateOrNull()
            val endLocal = end.trim().takeIf { it.isNotEmpty() }?.toLocalDateOrNull()
            when {
                startLocal == null -> error = "Укажите дату начала семестра"
                end.isNotBlank() && endLocal == null -> error = "Дата окончания в формате ГГГГ-ММ-ДД"
                endLocal != null && endLocal < startLocal -> error = "Семестр не может заканчиваться раньше начала"
                else -> scope.launch {
                    saving = true
                    val result = onSave(startLocal.toString(), endLocal?.toString())
                    saving = false
                    if (result.isSuccess) onDismiss() else {
                        error = result.exceptionOrNull()?.toUserMessage(
                            "Не удалось сохранить семестр. Проверьте подключение и попробуйте ещё раз.",
                        ) ?: "Не удалось сохранить семестр. Попробуйте ещё раз."
                    }
                }
            }
        },
        saving = saving,
        error = error,
    ) {
        Text(
            "Первая неделя от даты начала считается нечётной. Дату окончания можно не указывать.",
            style = MaterialTheme.typography.bodyMedium,
        )
        DateField(
            label = "Дата начала семестра",
            value = start,
            onValueChange = { start = it },
            enabled = !saving,
        )
        DateField(
            label = "Дата окончания (необязательно)",
            value = end,
            onValueChange = { end = it },
            enabled = !saving,
            optional = true,
        )
    }
}

data class DeleteRequest(
    val type: EntryType,
    val id: String,
    val title: String,
)

enum class EntryType {
    PAIR,
    ASSESSMENT,
    PRACTICE,
}
