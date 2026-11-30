package com.maruf.bcsprostuti.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.maruf.bcsprostuti.BcsApp
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** Fires at rollover / morning / afternoon / evening, then re-arms itself. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as BcsApp).container
        val pending = goAsync()
        container.scope.launch {
            try {
                container.handleAlarm(AlarmKind.of(intent.action))
            } finally {
                pending.finish()
            }
        }
    }
}

/** Re-schedules everything after reboot, app update, or a clock / time-zone change. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as BcsApp).container
        val pending = goAsync()
        container.scope.launch {
            try {
                container.routineTick()
            } finally {
                pending.finish()
            }
        }
    }
}

/** Safety net in case an alarm was missed (OEM battery killers): makes sure today exists and alarms are armed. */
class SafetyNetWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        (applicationContext as BcsApp).container.routineTick()
        return Result.success()
    }

    companion object {
        fun enqueue(context: Context) {
            val req = PeriodicWorkRequestBuilder<SafetyNetWorker>(3, TimeUnit.HOURS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("safety-net", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
