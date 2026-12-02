package com.maruf.bcsprostuti

import android.app.Application
import com.maruf.bcsprostuti.backup.BackupManager
import com.maruf.bcsprostuti.content.ConfigRepository
import com.maruf.bcsprostuti.content.ContentImporter
import com.maruf.bcsprostuti.content.RoutineRepository
import com.maruf.bcsprostuti.exam.ExamRepository
import com.maruf.bcsprostuti.core.DayClock
import com.maruf.bcsprostuti.data.AppDatabase
import com.maruf.bcsprostuti.notify.AlarmKind
import com.maruf.bcsprostuti.notify.AlarmScheduler
import com.maruf.bcsprostuti.notify.Notifier
import com.maruf.bcsprostuti.notify.Reminders
import com.maruf.bcsprostuti.plan.PlanRepository
import com.maruf.bcsprostuti.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Manual dependency container (no DI framework — keeps the build small and the code easy to follow). */
class AppContainer(val app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val db = AppDatabase.build(app)
    val config = ConfigRepository(app, db.kv())
    val settings = SettingsRepository(db.kv(), config, scope)
    val clock = DayClock(zone = { settings.knobs.value.zone() })
    val routines = RoutineRepository(db.kv())
    val quotes = com.maruf.bcsprostuti.quotes.QuoteStore(db.kv())
    val corrections = com.maruf.bcsprostuti.bank.Corrections(db.kv(), db.content())
    val importer = ContentImporter(app, db, config, routines, quotes)
    val plan = PlanRepository(db, config, settings, clock, routines)
    val weekly = com.maruf.bcsprostuti.weekly.WeeklyRepository(db, plan, clock)
    val exams = ExamRepository(db, config, settings, clock, plan, routines, weekly)
    val notifier = Notifier(app)
    val alarms = AlarmScheduler(app)
    val reminders = Reminders(db, plan, config, settings, notifier)
    val backup = BackupManager(app, db)

    init {
        // digit style for everything (also notifications built in receivers)
        scope.launch { settings.knobs.collect { com.maruf.bcsprostuti.core.Bn.latin = it.latinDigits } }
    }

    /** Hand-off from the custom-exam builder screen to the quiz screen. */
    @Volatile var pendingCustomExam: com.maruf.bcsprostuti.exam.CustomExamSpec? = null

    private val startupLock = Mutex()
    @Volatile private var started = false

    /** First run in this process: load config, import bundled content once per APK install. */
    private suspend fun startupOnce() = startupLock.withLock {
        if (started) return@withLock
        config.init()
        importer.importBundledIfNeeded()
        started = true
    }

    /** Safe to call any time (app open, boot, worker, alarms): it's idempotent. */
    suspend fun routineTick() {
        startupOnce()
        plan.ensureToday()
        alarms.scheduleAll(settings.current(), clock.millis())
        reminders.refreshOverdue()
    }

    suspend fun handleAlarm(kind: AlarmKind?) {
        routineTick()
        when (kind) {
            AlarmKind.MORNING -> reminders.morning()
            AlarmKind.AFTERNOON -> reminders.afternoon()
            AlarmKind.EVENING -> reminders.evening()
            AlarmKind.ROLLOVER, null -> Unit
        }
    }

    /** After any tick/untick: keep the persistent বকেয়া notification honest. */
    suspend fun afterTaskChange() {
        reminders.refreshOverdue()
    }
}
