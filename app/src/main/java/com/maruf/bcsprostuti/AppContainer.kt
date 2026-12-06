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
import androidx.room.withTransaction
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
    /** Cached question-bank metadata (পরীক্ষা / প্রশ্নব্যাংক / custom exam); invalidated whenever `question` rows change. */
    val questionIndex = com.maruf.bcsprostuti.bank.QuestionIndex(db.content()) { config.config.value }
    val corrections = com.maruf.bcsprostuti.bank.Corrections(db.kv(), db.content(), onChange = questionIndex::invalidate)
    val graduation = com.maruf.bcsprostuti.mistakes.Graduation(db, onQuestionsChanged = questionIndex::invalidate)
    val importer = ContentImporter(app, db, config, routines, quotes, onContentChanged = questionIndex::invalidate)
    val plan = PlanRepository(db, config, settings, clock, routines)
    val weekly = com.maruf.bcsprostuti.weekly.WeeklyRepository(db, plan, clock)
    val exams = ExamRepository(db, config, settings, clock, plan, routines, weekly, questionIndex, graduation)
    val notifier = Notifier(app)
    val alarms = AlarmScheduler(app)
    val reminders = Reminders(db, plan, config, settings, notifier)
    val backup = BackupManager(app, db, onRestored = questionIndex::invalidate)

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
        // mistakes mastered before the 3-different-days rule (v1.17) move to the question bank once
        runCatching { db.withTransaction { graduation.sweep(java.time.Instant.ofEpochMilli(clock.millis())) } }
        questionIndex.invalidate()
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
            else -> AlarmScheduler.PROMPTS.indexOf(kind).takeIf { it >= 0 }?.let { promptNotification(it) }
        }
    }

    /** Set by a recall notification's tap: আজ opens the "আজকের ৫টি ভুল প্রশ্ন" drawer. */
    val openPrompts = kotlinx.coroutines.flow.MutableStateFlow(false)

    /** One of today's 5 wrong-question prompts as a notification (skipped if already answered today). */
    private suspend fun promptNotification(i: Int) {
        val prompts = weekly.dailyPrompts()
        val m = prompts.getOrNull(i) ?: return
        if (m.id in weekly.promptsAnswered()) return
        val letters = com.maruf.bcsprostuti.mistakes.Srs.LETTERS
        val body = com.maruf.bcsprostuti.core.Bn.show(
            m.question.replace(Regex("</?u>"), "") + "\n" + m.options.mapIndexed { j, o -> "${letters.getOrElse(j) { "${j + 1}" }}) ${o.replace(Regex("</?u>"), "")}" }.joinToString("\n"),
        )
        notifier.show(
            Notifier.ID_PROMPT_BASE + i, Notifier.CH_RECALL,
            com.maruf.bcsprostuti.core.Bn.show("ভুল প্রশ্ন ${i + 1}/${prompts.size} — মনে আছে?"), body, openPrompts = true,
        )
    }

    /** After any tick/untick: keep the persistent বকেয়া notification honest. */
    suspend fun afterTaskChange() {
        reminders.refreshOverdue()
    }
}
