package com.studyschedule.app.core.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.studyschedule.app.ScheduleApplication

class RescheduleNotificationsWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as ScheduleApplication
        return runCatching {
            app.container.reminderManager.refresh()
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}

