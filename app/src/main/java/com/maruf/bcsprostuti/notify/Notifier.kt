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
            NotificationChannel(CH_ROUTINE, "রুটিন রিমাইন্ডার", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "সকাল, বিকেল ও রাতের রিমাইন্ডার"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_OVERDUE, "বকেয়া সতর্কতা", NotificationManager.IMPORTANCE_LOW).apply {
                description = "৩+ দিনের বকেয়া কাজের স্থায়ী নোটিফিকেশন"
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
    fun show(id: Int, channel: String, title: String, body: String, ongoing: Boolean = false) {
        if (!canPost()) return
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_alpana)
            .setColor(0xFF2E3F7F.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openTodayIntent())
            .setAutoCancel(!ongoing)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(ongoing)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }

    fun cancel(id: Int) = NotificationManagerCompat.from(context).cancel(id)

    private fun openTodayIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_TODAY, true)
        }
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val CH_ROUTINE = "routine"
        const val CH_OVERDUE = "overdue"
        const val ID_MORNING = 1
        const val ID_AFTERNOON = 2
        const val ID_EVENING = 3
        const val ID_OVERDUE = 4
    }
}
