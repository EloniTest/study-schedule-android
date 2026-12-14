package com.studyschedule.app.core

import android.content.Context
import com.studyschedule.app.core.notify.NotificationScheduler
import com.studyschedule.app.core.notify.ReminderManager
import com.studyschedule.app.data.local.AppDatabase
import com.studyschedule.app.data.local.AuthSessionStore
import com.studyschedule.app.data.remote.SupabaseApi
import com.studyschedule.app.data.repository.AdminRepository
import com.studyschedule.app.data.repository.AuthRepository
import com.studyschedule.app.data.repository.ScheduleRepository
import com.studyschedule.app.data.repository.SettingsRepository
import kotlinx.serialization.json.Json

class AppContainer(context: Context) {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }
    val api = SupabaseApi(json = json)
    val authRepository = AuthRepository(api, AuthSessionStore(context))
    val database = AppDatabase.create(context)
    val scheduleRepository = ScheduleRepository(api, authRepository, database, json)
    val settingsRepository = SettingsRepository(context)
    val adminRepository = AdminRepository(api, authRepository)
    val notificationScheduler = NotificationScheduler(context)
    val reminderManager = ReminderManager(
        scheduleRepository = scheduleRepository,
        settingsRepository = settingsRepository,
        authRepository = authRepository,
        scheduler = notificationScheduler,
    )
}

