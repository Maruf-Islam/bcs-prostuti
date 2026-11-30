package com.maruf.bcsprostuti.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.maruf.bcsprostuti.core.DayClock
import com.maruf.bcsprostuti.settings.Knobs
import java.time.LocalTime

enum class AlarmKind(val action: String, val requestCode: Int) {
    ROLLOVER("com.maruf.bcsprostuti.alarm.ROLLOVER", 100),
    MORNING("com.maruf.bcsprostuti.alarm.MORNING", 101),
    AFTERNOON("com.maruf.bcsprostuti.alarm.AFTERNOON", 102),
    EVENING("com.maruf.bcsprostuti.alarm.EVENING", 103),
    ;

    companion object {
        fun of(action: String?) = entries.firstOrNull { it.action == action }
    }
}

/** Exact, Doze-safe alarms for rollover and the three daily nudges. Re-armed after every fire, boot and app start. */
class AlarmScheduler(private val context: Context) {
    private val am = context.getSystemService(AlarmManager::class.java)

    fun canScheduleExact(): Boolean = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()

    fun scheduleAll(k: Knobs, nowMillis: Long = System.currentTimeMillis()) {
        val zone = k.zone()
        schedule(AlarmKind.ROLLOVER, DayClock.nextTrigger(nowMillis, LocalTime.of(0, 0, 30), zone))
        schedule(AlarmKind.MORNING, DayClock.nextTrigger(nowMillis, k.morning, zone))
        if (k.afternoonNudge) {
            schedule(AlarmKind.AFTERNOON, DayClock.nextTrigger(nowMillis, k.afternoon, zone))
        } else cancel(AlarmKind.AFTERNOON)
        schedule(AlarmKind.EVENING, DayClock.nextTrigger(nowMillis, k.evening, zone))
    }

    private fun schedule(kind: AlarmKind, atMillis: Long) {
        val pi = pending(kind)
        if (canScheduleExact()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        }
    }

    private fun cancel(kind: AlarmKind) = am.cancel(pending(kind))

    private fun pending(kind: AlarmKind): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).setAction(kind.action)
        return PendingIntent.getBroadcast(
            context, kind.requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
