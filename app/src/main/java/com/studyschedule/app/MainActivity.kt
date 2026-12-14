package com.studyschedule.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.studyschedule.app.ui.StudyScheduleApp
import com.studyschedule.app.ui.theme.StudyScheduleTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ScheduleApplication).container
        setContent {
            StudyScheduleTheme {
                StudyScheduleApp(container)
            }
        }
    }
}
