package com.studyschedule.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.studyschedule.app.domain.NotificationSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "schedule_settings")

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<NotificationSettings> = dataStore.data.map { prefs ->
        NotificationSettings(
            enabled = prefs[KEY_ENABLED] ?: true,
            pairLeadMinutes = prefs[KEY_PAIR_LEAD_MINUTES] ?: 15,
            assessmentLeadHours = prefs[KEY_ASSESSMENT_LEAD_HOURS] ?: 3,
            practiceLeadDays = prefs[KEY_PRACTICE_LEAD_DAYS] ?: 2,
            practiceReminderTime = prefs[KEY_PRACTICE_TIME] ?: "00:00",
        )
    }

    suspend fun current(): NotificationSettings = settings.first()

    suspend fun update(settings: NotificationSettings) {
        dataStore.edit { prefs ->
            prefs[KEY_ENABLED] = settings.enabled
            prefs[KEY_PAIR_LEAD_MINUTES] = settings.pairLeadMinutes
            prefs[KEY_ASSESSMENT_LEAD_HOURS] = settings.assessmentLeadHours
            prefs[KEY_PRACTICE_LEAD_DAYS] = settings.practiceLeadDays
            prefs[KEY_PRACTICE_TIME] = settings.practiceReminderTime
        }
    }

    private companion object {
        val KEY_ENABLED = booleanPreferencesKey("enabled")
        val KEY_PAIR_LEAD_MINUTES = intPreferencesKey("pair_lead_minutes")
        val KEY_ASSESSMENT_LEAD_HOURS = intPreferencesKey("assessment_lead_hours")
        val KEY_PRACTICE_LEAD_DAYS = intPreferencesKey("practice_lead_days")
        val KEY_PRACTICE_TIME = stringPreferencesKey("practice_reminder_time")
    }
}

