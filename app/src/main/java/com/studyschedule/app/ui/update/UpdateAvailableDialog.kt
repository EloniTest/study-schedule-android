package com.studyschedule.app.ui.update

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import com.studyschedule.app.domain.model.AvailableUpdate

@Composable
fun UpdateAvailableDialog(
    update: AvailableUpdate,
    onLater: () -> Unit,
    onNow: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
        title = { Text("Доступно обновление") },
        text = {
            Text(
                "Вышла новая версия приложения ${update.versionName}. " +
                    "Откройте страницу релиза, скачайте APK и установите его поверх текущей версии — " +
                    "сохранённые данные и личные правки останутся на месте.",
            )
        },
        confirmButton = {
            Button(onClick = onNow) {
                Text("Обновить сейчас")
            }
        },
        dismissButton = {
            TextButton(onClick = onLater) {
                Text("Обновить позже")
            }
        },
    )
}
