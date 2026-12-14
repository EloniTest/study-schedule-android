package com.studyschedule.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B5E20),
    onPrimary = Color.White,
    secondary = Color(0xFF4C6B4D),
    tertiary = Color(0xFF386A6A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AD88A),
    onPrimary = Color(0xFF00390D),
    secondary = Color(0xFFB4CCB4),
    tertiary = Color(0xFFA0CFCF),
)

@Composable
fun StudyScheduleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
