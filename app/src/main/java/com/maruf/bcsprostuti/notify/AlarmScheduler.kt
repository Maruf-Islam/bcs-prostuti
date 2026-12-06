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
    /** Weekly routine: today's 5 wrong-question recall prompts, one per alarm. */
    PROMPT1("com.maruf.bcsprostuti.alarm.PROMPT1", 110),
    PROMPT2("com.maruf.bcsprostuti.alarm.PROMPT2", 111),
    PROMPT3("com.maruf.bcsprostuti.alarm.PROMPT3", 112),
    PROMPT4("com.maruf.bcsprostuti.alarm.PROMPT4", 113),
    PROMPT5("com.maruf.bcsprostuti.alarm.PROMPT5", 114),
    BEDTIME("com.maruf.bcsprostuti.alarm.BEDTIME", 120),
    SYNC("com.maruf.bcsprostuti.alarm.SYNC", 121),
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
        PROMPTS.forEachIndexed { i, kind -> schedule(kind, DayClock.nextTrigger(nowMillis, PROMPT_TIMES[i], zone)) }
        if (k.bedtimeRecall) schedule(AlarmKind.BEDTIME, DayClock.nextTrigger(nowMillis, k.bedtime, zone)) else cancel(AlarmKind.BEDTIME)
    }

    companion object {
        val PROMPTS = listOf(AlarmKind.PROMPT1, AlarmKind.PROMPT2, AlarmKind.PROMPT3, AlarmKind.PROMPT4, AlarmKind.PROMPT5)
        /** Spread over the waking day (outside the default quiet hours 00:00–06:00). */
        val PROMPT_TIMES: List<LocalTime> = listOf(LocalTime.of(9, 0), LocalTime.of(11, 30), LocalTime.of(14, 30), LocalTime.of(17, 30), LocalTime.of(20, 30))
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
