package com.studyschedule.app.core.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.studyschedule.app.ScheduleApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as ScheduleApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.container.reminderManager.refresh()
            } finally {
                pendingResult.finish()
            }
        }
    }
}

