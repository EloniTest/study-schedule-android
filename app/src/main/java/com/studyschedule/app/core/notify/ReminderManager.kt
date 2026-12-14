package com.studyschedule.app.core.notify

import com.studyschedule.app.data.repository.AuthRepository
import com.studyschedule.app.data.repository.ScheduleRepository
import com.studyschedule.app.data.repository.SettingsRepository

/**
 * Связывает хранилище расписания, настройки и AlarmManager.
 *
 * Зритель получает уведомления по своей личной копии. Владелец и
 * администраторы — по опубликованному расписанию, потому что черновик ещё
 * не является обещанием для зрителей.
 */
class ReminderManager(
    private val scheduleRepository: ScheduleRepository,
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
    private val scheduler: NotificationScheduler,
) {
    suspend fun refresh() {
        val settings = settingsRepository.current()
        val document = if (authRepository.isAdminOrOwner()) {
            scheduleRepository.getPublished()
        } else {
            scheduleRepository.getEffective()
        }
        scheduler.schedule(document, settings)
    }
}

