package com.maruf.bcsprostuti.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.maruf.bcsprostuti.MainActivity
import com.maruf.bcsprostuti.R

class Notifier(private val context: Context) {

    fun createChannels() {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_ROUTINE, "Routine reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Morning, afternoon and evening reminders"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_RECALL, "Mistake recall", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "5 earlier mistakes a day, spread over the day"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_UPDATES, "App updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A new version of the app is on GitHub"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_OVERDUE, "Overdue alerts", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Persistent notice for tasks overdue 3+ days"
            },
        )
    }

    fun canPost(): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission")
    fun show(id: Int, channel: String, title: String, body: String, ongoing: Boolean = false, openPrompts: Boolean = false, openRecall: Boolean = false) {
        if (!canPost()) return
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_alpana)
            .setColor(0xFF2E3F7F.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openTodayIntent(openPrompts, openRecall))
            .setAutoCancel(!ongoing)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(ongoing)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }

    fun cancel(id: Int) = NotificationManagerCompat.from(context).cancel(id)

    /**
     * "New version vX.Y" with the GitHub link in the text. Tap = the release page in the browser;
     * "Download APK" = the APK file directly; "Open app" = Settings → Updates (in-app download & install).
     */
    @SuppressLint("MissingPermission")
    fun showUpdate(tag: String, current: String, pageUrl: String, apkUrl: String?) {
        if (!canPost() || pageUrl.isBlank()) return
        fun browse(url: String, code: Int) = PendingIntent.getActivity(
            context, code, Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val body = "Version $tag is out (you have $current). Download it from GitHub:\n$pageUrl"
        val n = NotificationCompat.Builder(context, CH_UPDATES)
            .setSmallIcon(R.drawable.ic_stat_alpana)
            .setColor(0xFF2E3F7F.toInt())
            .setContentTitle("BCS Prostuti update: $tag")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(browse(pageUrl, 40))
            .apply { if (!apkUrl.isNullOrBlank()) addAction(0, "Download APK", browse(apkUrl, 41)) }
            .addAction(0, "Open app", PendingIntent.getActivity(
                context, 42,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .build()
        NotificationManagerCompat.from(context).notify(ID_UPDATE, n)
    }

    private fun openTodayIntent(openPrompts: Boolean = false, openRecall: Boolean = false): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_TODAY, true)
            putExtra(MainActivity.EXTRA_OPEN_PROMPTS, openPrompts)
            putExtra(MainActivity.EXTRA_OPEN_RECALL, openRecall)
        }
        return PendingIntent.getActivity(context, if (openRecall) 2 else if (openPrompts) 1 else 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val CH_ROUTINE = "routine"
        const val CH_OVERDUE = "overdue"
        const val CH_RECALL = "recall"
        const val CH_UPDATES = "updates"
        const val ID_UPDATE = 30
        const val ID_BEDTIME = 20
        /** 10..14: the 5 recall prompts */
        const val ID_PROMPT_BASE = 10
        const val ID_MORNING = 1
        const val ID_AFTERNOON = 2
        const val ID_EVENING = 3
        const val ID_OVERDUE = 4
    }
}
