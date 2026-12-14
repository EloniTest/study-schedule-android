package com.studyschedule.app.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.studyschedule.app.domain.ScheduleCalendar
import com.studyschedule.app.domain.toLocalDateOrNull
import com.studyschedule.app.domain.toShortString
import com.studyschedule.app.domain.toLocalTimeOrNull
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun DateField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    optional: Boolean = false,
) {
    val context = LocalContext.current
    val initial = value.toLocalDateOrNull() ?: LocalDate.now(ScheduleCalendar.MOSCOW_ZONE)
    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        enabled = enabled,
        label = { Text(label) },
        modifier = modifier,
        singleLine = true,
        trailingIcon = {
            Row {
                if (optional && value.isNotBlank()) {
                    IconButton(onClick = { onValueChange("") }, enabled = enabled) {
                        Icon(Icons.Default.Clear, contentDescription = "Очистить дату")
                    }
                }
                IconButton(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                onValueChange(LocalDate.of(year, month + 1, day).toString())
                            },
                            initial.year,
                            initial.monthValue - 1,
                            initial.dayOfMonth,
                        ).show()
                    },
                    enabled = enabled,
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = "Выбрать дату")
                }
            }
        },
    )
}

@Composable
fun TimeField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val context = LocalContext.current
    val initial = value.toLocalTimeOrNull() ?: LocalTime.of(9, 0)
    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        enabled = enabled,
        label = { Text(label) },
        modifier = modifier,
        singleLine = true,
        trailingIcon = {
            IconButton(
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute ->
                            onValueChange(LocalTime.of(hour, minute).toShortString())
                        },
                        initial.hour,
                        initial.minute,
                        true,
                    ).show()
                },
                enabled = enabled,
            ) {
                Icon(Icons.Default.Schedule, contentDescription = "Выбрать время")
            }
        },
    )
}
