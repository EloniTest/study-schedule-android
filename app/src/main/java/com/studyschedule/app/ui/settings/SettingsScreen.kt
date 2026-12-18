package com.studyschedule.app.ui.settings

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studyschedule.app.BuildConfig
import com.studyschedule.app.core.AppContainer
import com.studyschedule.app.domain.NotificationSettings
import com.studyschedule.app.domain.model.UserRole
import com.studyschedule.app.domain.toLocalTimeOrNull
import com.studyschedule.app.ui.components.TimeField
import com.studyschedule.app.ui.common.toUserMessage
import com.studyschedule.app.ui.settingsViewModelFactory
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onLogin: () -> Unit,
) {
    val viewModel: SettingsViewModel = viewModel(factory = settingsViewModelFactory(container))
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    var enabled by remember(state.settings) { mutableStateOf(state.settings.enabled) }
    var pairLead by remember(state.settings) { mutableStateOf(state.settings.pairLeadMinutes.toString()) }
    var assessmentLead by remember(state.settings) { mutableStateOf(state.settings.assessmentLeadHours.toString()) }
    var practiceLead by remember(state.settings) { mutableStateOf(state.settings.practiceLeadDays.toString()) }
    var practiceTime by remember(state.settings) { mutableStateOf(state.settings.practiceReminderTime) }
    var localError by remember { mutableStateOf<String?>(null) }
    var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    var exactAlarmsAllowed by remember { mutableStateOf(hasExactAlarmPermission(context)) }
    var showPasswordDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsGranted = granted
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsGranted = hasNotificationPermission(context)
        exactAlarmsAllowed = hasExactAlarmPermission(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Уведомления", style = MaterialTheme.typography.titleLarge)
            Text(
                "Настройки действуют на этом устройстве. Тайминги можно менять; включение конкретной записи задаётся в её карточке.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Уведомления включены",
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = pairLead,
                    onValueChange = { pairLead = it.filter(Char::isDigit) },
                    label = { Text("Пара, минут") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = assessmentLead,
                    onValueChange = { assessmentLead = it.filter(Char::isDigit) },
                    label = { Text("Зачёт/экзамен, часов") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = practiceLead,
                    onValueChange = { practiceLead = it.filter(Char::isDigit) },
                    label = { Text("Практика, дней") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                TimeField(
                    label = "Время напоминания о практике",
                    value = practiceTime,
                    onValueChange = { practiceTime = it },
                    modifier = Modifier.weight(1f),
                )
            }
            localError?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            state.message?.let {
                Text(it, color = MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = {
                    val settings = NotificationSettings(
                        enabled = enabled,
                        pairLeadMinutes = pairLead.toIntOrNull() ?: 0,
                        assessmentLeadHours = assessmentLead.toIntOrNull() ?: 0,
                        practiceLeadDays = practiceLead.toIntOrNull() ?: 0,
                        practiceReminderTime = practiceTime,
                    )
                    localError = validateSettings(settings)
                    if (localError == null) {
                        scope.launch { viewModel.save(settings) }
                    }
                },
                enabled = !state.saving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.saving) "Сохранение…" else "Сохранить настройки")
            }

            Text("Разрешения", style = MaterialTheme.typography.titleLarge)
            PermissionRow(
                text = if (notificationsGranted) "Уведомления: разрешены" else "Уведомления: запрещены",
                actionText = if (notificationsGranted) "Настройки" else "Разрешить",
                onClick = {
                    if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openNotificationSettings(context)
                    }
                },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PermissionRow(
                    text = if (exactAlarmsAllowed) {
                        "Точные будильники: разрешены"
                    } else {
                        "Точные будильники: запрещены — напоминания могут задерживаться"
                    },
                    actionText = "Настройки",
                    onClick = { openExactAlarmSettings(context) },
                )
            }

            Text("Аккаунт", style = MaterialTheme.typography.titleLarge)
            val session = state.session
            if (session == null) {
                Text(
                    "Вы не вошли. Зрительский режим работает без аккаунта.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onLogin,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Войти")
                }
            } else {
                Text("Логин: ${session.username}")
                Text(
                    text = when (session.role) {
                        UserRole.OWNER -> "Роль: владелец"
                        UserRole.ADMIN -> "Роль: администратор"
                    },
                )
                OutlinedButton(
                    onClick = { showPasswordDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Сменить пароль")
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val result = viewModel.signOut()
                            if (result.isSuccess) {
                                viewModel.state.value.message?.let {
                                    Toast.makeText(context, it, Toast.LENGTH_LONG).show()
                                }
                                viewModel.clearMessages()
                                onBack()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Выйти")
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Версия приложения: ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showPasswordDialog) {
        var newPassword by remember { mutableStateOf("") }
        var repeatPassword by remember { mutableStateOf("") }
        var passwordError by remember { mutableStateOf<String?>(null) }
        var changing by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!changing) showPasswordDialog = false },
            title = { Text("Сменить пароль") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("Новый пароль") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !changing,
                    )
                    OutlinedTextField(
                        value = repeatPassword,
                        onValueChange = { repeatPassword = it },
                        label = { Text("Повторите пароль") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !changing,
                    )
                    passwordError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            newPassword.length < 6 -> passwordError = "Минимум 6 символов"
                            newPassword != repeatPassword -> passwordError = "Пароли не совпадают"
                            else -> scope.launch {
                                changing = true
                                val result = viewModel.changePassword(newPassword)
                                changing = false
                                if (result.isSuccess) {
                                    showPasswordDialog = false
                                } else {
                                    passwordError = result.exceptionOrNull()?.toUserMessage(
                                        "Не удалось сменить пароль. Проверьте подключение и попробуйте ещё раз.",
                                    )
                                }
                            }
                        }
                    },
                    enabled = !changing,
                ) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPasswordDialog = false },
                    enabled = !changing,
                ) {
                    Text("Отмена")
                }
            },
        )
    }
}

@Composable
private fun PermissionRow(
    text: String,
    actionText: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, modifier = Modifier.weight(1f))
        TextButton(onClick = onClick) {
            Text(actionText)
        }
    }
}

private fun validateSettings(settings: NotificationSettings): String? = when {
    settings.pairLeadMinutes !in 1..180 -> "Уведомление о паре — от 1 до 180 минут"
    settings.assessmentLeadHours !in 1..24 -> "Уведомление о зачёте/экзамене — от 1 до 24 часов"
    settings.practiceLeadDays !in 1..30 -> "Уведомление о практике — от 1 до 30 дней"
    settings.practiceReminderTime.toLocalTimeOrNull() == null -> "Время напоминания о практике в формате ЧЧ:ММ"
    else -> null
}

private fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
}

private fun hasExactAlarmPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    return context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
}

private fun openNotificationSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
            },
        )
    }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    runCatching {
        context.startActivity(
            Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            },
        )
    }
}
