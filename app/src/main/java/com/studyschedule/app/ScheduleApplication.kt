package com.studyschedule.app

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.studyschedule.app.core.AppContainer
import com.studyschedule.app.core.notify.NotificationHelper
import com.studyschedule.app.core.notify.RescheduleNotificationsWorker
import com.studyschedule.app.core.notify.SyncPublishedWorker
import com.studyschedule.app.core.update.UpdateCheckWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Точка входа: собирает зависимости, создаёт канал уведомлений и запускает
 * периодический пересчёт локальных будильников.
 */
class ScheduleApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannel(this)
        appScope.launch {
            container.reminderManager.refresh()
        }
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RescheduleNotificationsWorker>(12, TimeUnit.HOURS).build(),
        )
        val networkConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SyncPublishedWorker>(6, TimeUnit.HOURS)
                .setConstraints(networkConstraints)
                .build(),
        )
        WorkManager.getInstance(this).enqueueUniqueWork(
            SYNC_ON_START_WORK,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<SyncPublishedWorker>()
                .setConstraints(networkConstraints)
                .build(),
        )
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            UPDATE_CHECK_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS)
                .setConstraints(networkConstraints)
                .build(),
        )
    }

    private companion object {
        const val WORK_NAME = "schedule-notifications"
        const val SYNC_WORK_NAME = "schedule-sync"
        const val SYNC_ON_START_WORK = "schedule-sync-on-start"
        const val UPDATE_CHECK_WORK_NAME = "app-update-check"
    }
}
