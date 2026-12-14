package com.studyschedule.app.ui.admin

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studyschedule.app.core.AppContainer
import com.studyschedule.app.data.remote.AdminAccount
import com.studyschedule.app.ui.adminViewModelFactory
import kotlinx.coroutines.launch
import java.security.SecureRandom

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val viewModel: AdminViewModel = viewModel(factory = adminViewModelFactory(container))
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateDialog by remember { mutableStateOf(false) }
    var resetAccount by remember { mutableStateOf<AdminAccount?>(null) }
    var deleteAccount by remember { mutableStateOf<AdminAccount?>(null) }

    LaunchedEffect(state.error, state.message) {
        val message = state.error ?: state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearMessages()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Администраторы") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Обновить")
                    }
                },
            )
        },
        floatingActionButton = {
            if (state.isOwner) {
                FloatingActionButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Добавить администратора")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when {
            !state.isOwner -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Раздел доступен только владельцу",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    if (state.loading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Text(
                        "Пароли видны только владельцу. При сбросе старый пароль перестаёт работать.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    if (state.accounts.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.loading) {
                                CircularProgressIndicator()
                            } else {
                                Text(
                                    "Администраторов пока нет",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.accounts.sortedBy { it.username }, key = { it.id }) { account ->
                                AdminCard(
                                    account = account,
                                    onResetPassword = { resetAccount = account },
                                    onDelete = { deleteAccount = account },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var username by remember { mutableStateOf("") }
        var password by remember { mutableStateOf(generatePassword()) }
        var error by remember { mutableStateOf<String?>(null) }
        var saving by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!saving) showCreateDialog = false },
            title = { Text("Новый администратор") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.trim().lowercase() },
                        label = { Text("Логин") },
                        singleLine = true,
                        enabled = !saving,
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Пароль") },
                        singleLine = true,
                        enabled = !saving,
                    )
                    TextButton(
                        onClick = { password = generatePassword() },
                        enabled = !saving,
                    ) {
                        Text("Сгенерировать пароль")
                    }
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (username.isBlank() || password.length < 6) {
                            error = "Укажите логин и пароль не короче 6 символов"
                        } else {
                            scope.launch {
                                saving = true
                                val result = viewModel.create(username, password)
                                saving = false
                                if (result.isSuccess) {
                                    showCreateDialog = false
                                } else {
                                    error = result.exceptionOrNull()?.message ?: "Не удалось создать администратора"
                                }
                            }
                        }
                    },
                    enabled = !saving,
                ) {
                    Text("Создать")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }, enabled = !saving) {
                    Text("Отмена")
                }
            },
        )
    }

    resetAccount?.let { account ->
        var newPassword by remember(account.id) { mutableStateOf(generatePassword()) }
        var error by remember(account.id) { mutableStateOf<String?>(null) }
        var saving by remember(account.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!saving) resetAccount = null },
            title = { Text("Сменить пароль") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Администратор: ${account.username}")
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("Новый пароль") },
                        singleLine = true,
                        enabled = !saving,
                    )
                    TextButton(
                        onClick = { newPassword = generatePassword() },
                        enabled = !saving,
                    ) {
                        Text("Сгенерировать пароль")
                    }
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPassword.length < 6) {
                            error = "Минимум 6 символов"
                        } else {
                            scope.launch {
                                saving = true
                                val result = viewModel.resetPassword(account, newPassword)
                                saving = false
                                if (result.isSuccess) {
                                    resetAccount = null
                                } else {
                                    error = result.exceptionOrNull()?.message ?: "Не удалось сменить пароль"
                                }
                            }
                        }
                    },
                    enabled = !saving,
                ) {
                    Text("Сменить")
                }
            },
            dismissButton = {
                TextButton(onClick = { resetAccount = null }, enabled = !saving) {
                    Text("Отмена")
                }
            },
        )
    }

    deleteAccount?.let { account ->
        AlertDialog(
            onDismissRequest = { deleteAccount = null },
            title = { Text("Удалить администратора?") },
            text = { Text("Пользователь «${account.username}» потеряет доступ к редактированию расписания.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteAccount = null
                        scope.launch {
                            val result = viewModel.delete(account)
                            if (result.isFailure) {
                                snackbarHostState.showSnackbar(
                                    result.exceptionOrNull()?.message ?: "Не удалось удалить администратора",
                                )
                            }
                        }
                    },
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteAccount = null }) {
                    Text("Отмена")
                }
            },
        )
    }
}

@Composable
private fun AdminCard(
    account: AdminAccount,
    onResetPassword: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = account.username,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Пароль: ${account.password ?: "—"}",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onResetPassword) {
                    Text("Сменить пароль")
                }
                TextButton(onClick = onDelete) {
                    Text("Удалить")
                }
            }
        }
    }
}

private fun generatePassword(): String {
    val alphabet = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val random = SecureRandom()
    return buildString {
        repeat(12) {
            append(alphabet[random.nextInt(alphabet.length)])
        }
    }
}
