package com.studyschedule.app.core.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.studyschedule.app.ScheduleApplication

/**
 * Забирает опубликованное расписание, когда есть сеть. Это нужно, чтобы
 * зритель получал обновления без ручного обновления, а офлайн-кэш постепенно
 * догонял сервер.
 */
class SyncPublishedWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as ScheduleApplication
        if (!app.container.authRepository.isConfigured()) return Result.success()
        val result = app.container.scheduleRepository.syncPublished()
        return if (result.isSuccess) {
            app.container.reminderManager.refresh()
            Result.success()
        } else {
            Result.retry()
        }
    }
}

