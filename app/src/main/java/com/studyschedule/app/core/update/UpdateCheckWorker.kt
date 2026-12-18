package com.studyschedule.app.core.update

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.studyschedule.app.ScheduleApplication
import com.studyschedule.app.data.remote.UpdateCheckException
import kotlinx.coroutines.CancellationException

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val application = applicationContext as? ScheduleApplication ?: return Result.success()
        return try {
            application.container.updateRepository.checkIfDue()
            Result.success()
        } catch (error: UpdateCheckException) {
            if (error.retryable) Result.retry() else Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
