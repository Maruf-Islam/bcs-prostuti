package com.maruf.bcsprostuti.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.maruf.bcsprostuti.BcsApp
import java.util.concurrent.TimeUnit

/** Daily silent content sync + update check (unmetered network only; failures are ignored until the next run). */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as BcsApp).container
        if (!c.settings.current().autoSync) return Result.success()
        c.sync.syncNow()
        c.community.syncNow()
        c.updater.check()
        return Result.success()
    }

    companion object {
        private const val NAME = "content-sync"

        fun schedule(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) { wm.cancelUniqueWork(NAME); wm.cancelUniqueWork("community-sync"); return }
            val req = PeriodicWorkRequestBuilder<SyncWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
                .build()
            wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
            CommunityWorker.schedule(context)
        }
    }
}

/**
 * Every 6 hours on any network (when auto-sync is on): the app update check (latest.json is tiny; a new version is
 * announced by a notification with the GitHub link) and the community library — upload my pending notes/quotes,
 * download what others added (small rows; a note's HTML only once) — when the library is configured.
 */
class CommunityWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as BcsApp).container
        if (!c.settings.current().autoSync) return Result.success()
        c.updater.check()
        if (c.community.configured) c.community.syncNow()
        return Result.success()
    }

    companion object {
        private const val NAME = "community-sync"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<CommunityWorker>(6, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
