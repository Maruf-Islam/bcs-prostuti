package com.maruf.bcsprostuti.plan

import androidx.room.withTransaction
import com.maruf.bcsprostuti.content.ConfigRepository
import com.maruf.bcsprostuti.content.RoutinePlan
import com.maruf.bcsprostuti.content.RoutineRepository
import com.maruf.bcsprostuti.data.TrackState
import com.maruf.bcsprostuti.mistakes.Srs
import com.maruf.bcsprostuti.settings.Knobs
import com.maruf.bcsprostuti.weekly.UserEdits
import com.maruf.bcsprostuti.weekly.Week
import com.maruf.bcsprostuti.weekly.WeeklyEngine
import com.maruf.bcsprostuti.weekly.WeeklyInput
import java.time.Instant
import com.maruf.bcsprostuti.core.DayClock
import com.maruf.bcsprostuti.data.AppDatabase
import com.maruf.bcsprostuti.data.DayPlan
import com.maruf.bcsprostuti.data.KvEntry
import com.maruf.bcsprostuti.data.TaskEntity
import com.maruf.bcsprostuti.data.TaskStatus
import com.maruf.bcsprostuti.data.VocabProgress
import com.maruf.bcsprostuti.settings.SettingsRepository
import com.maruf.bcsprostuti.stats.DayRecord
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class LoadSuggestion(val fromSubjects: Int, val toSubjects: Int, val fromItems: Int, val toItems: Int)

/** Applies the pure PlanEngine to the database: rollover, ticking, splitting, catch-up, close-out. */
class PlanRepository(
    private val db: AppDatabase,
    private val configRepo: ConfigRepository,
    private val settings: SettingsRepository,
    private val clock: DayClock,
    private val routines: RoutineRepository,
) {
    private val mutex = Mutex()
    private val tasks get() = db.tasks()
    private val kv get() = db.kv()

    /** Today in the configured zone, never earlier than the last planned day. */
    suspend fun today(): Long = DayClock.guardedDay(clock.today(), kv.get(KEY_LAST_PLANNED)?.value?.toLongOrNull())

    /**
     * Day rollover. Idempotent: does nothing if today's plan exists. Otherwise finalizes earlier days,
     * refreshes carried-over ages and generates today's new tasks. Missed days are not back-filled.
     */
    suspend fun ensureToday(): Long = mutex.withLock {
        val today = today()
        db.withTransaction {
            // Optional mistake review never stacks across days: expire any skipped one from earlier days.
            tasks.archiveOpenBefore(TaskType.REVIEW, today)
            if (db.dayPlans().get(today) == null) {
                finalizeBefore(today)
                tasks.refreshCarried(today)
                generate(today)
                kv.put(KvEntry(KEY_LAST_PLANNED, today.toString()))
            }
        }
        today
    }

    private suspend fun finalizeBefore(today: Long) {
        for (plan in db.dayPlans().unfinalizedBefore(today)) {
            val r = record(plan.day)
            db.dayPlans().upsert(
                plan.copy(
                    finalized = true, total = r.total, done = r.done,
                    mandatoryTotal = r.mandatoryTotal, mandatoryDone = r.mandatoryDone, complete = r.complete,
                ),
            )
        }
    }

    /** Live stats for a day from the task table. */
    suspend fun record(day: Long): DayRecord = recordOf(day, tasks.parentsOnDay(day))

    private suspend fun generate(today: Long) {
        val knobs = settings.current()
        if (knobs.routineId == Week.ROUTINE_ID) { generateWeekly(today, knobs); return }
        val cfg = configRepo.config.value
        val c = db.content()
        val tracks = db.tracks().all().associateBy { it.trackKey }

        val vocab = c.vocabIndex()
        val real = vocab.filter { !it.sample }.map { it.id }
        val sample = vocab.filter { it.sample }.map { it.id }
        val progress = db.vocabProgress().all().associateBy { it.wordId }
        val active = real.ifEmpty { sample }
        val reviewOrder = active.sortedWith(
            compareByDescending<String> { progress[it]?.missCount ?: 0 }
                .thenBy { progress[it]?.lastShownDay ?: Long.MIN_VALUE },
        )

        val memo = c.memoIndex().groupBy { it.topicId }.mapValues { (_, rows) ->
            MemoPool(rows.filter { !it.sample }.map { it.id }, rows.filter { it.sample }.map { it.id })
        }
        val chapters = c.bookChapters().groupBy { it.subjectId }
            .mapValues { (_, list) -> list.map { ChapterRef(it.id, it.title, it.pageStart, it.pageEnd) } }

        val routine = activeRoutine(knobs, today, tracks)
        val waiting = routine == null && knobs.routineId.isNotBlank() && (knobs.routineStartDay()?.let { today < it } ?: true)
        val mode = routine?.let { "routine:${it.doc.id}@${knobs.routineStart}" } ?: if (waiting) MODE_WAITING else MODE_ROTATION
        val prevMode = kv.get(KEY_MODE)?.value ?: MODE_ROTATION
        var trackMap = tracks
        if (prevMode != mode) {
            // Leaving a mode: retire its open tasks so they don't haunt the বকেয়া list forever.
            if (prevMode != MODE_WAITING) tasks.archiveOpen(if (prevMode == MODE_ROTATION) TaskType.ROTATION_TYPES else TaskType.ROUTINE_TYPES)
            if (routine != null) {
                // (Re)starting a routine: every slot begins at Day 1.
                val reset = RoutinePlan.SLOTS.map { TrackState(Tracks.routine(it)) }
                db.tracks().upsertAll(reset)
                trackMap = tracks + reset.associateBy { it.trackKey }
            }
            kv.put(KvEntry(KEY_MODE, mode))
        }
        val openNow = tasks.openParents().map { it.trackKey }.toSet()
        val now = Instant.ofEpochMilli(clock.millis())
        val due = db.mistakes().all().count { it.options.isNotEmpty() && Srs.isDue(it, now) }

        val out = PlanEngine.plan(
            PlanInput(
                today = today, knobs = knobs, config = cfg, openTrackKeys = openNow, tracks = trackMap,
                vocabRealIds = real, vocabSampleIds = sample, vocabWords = vocab.associate { it.id to it.word },
                vocabReviewOrder = reviewOrder, memoItems = memo, chapters = chapters,
                catchUp = false, routine = routine, dueMistakes = due, rotation = !waiting,
            ),
        )
        insertPlanned(today, out.tasks, startOrder = 0)
        db.tracks().upsertAll(out.trackUpdates)

        out.tasks.firstOrNull { it.type == TaskType.VOCAB }?.let { t ->
            db.vocabProgress().upsertAll(t.items.map { id ->
                val p = progress[id] ?: VocabProgress(id)
                p.copy(shownCount = p.shownCount + 1, lastShownDay = today)
            })
        }
        db.dayPlans().upsert(DayPlan(day = today, generatedAt = clock.millis()))
    }

    // ---------------- Weekly-stack routine ----------------

    /** Weekly mode: switch modes if needed, then assign today's tracks + the mistake review. */
    private suspend fun generateWeekly(today: Long, knobs: Knobs) {
        val started = knobs.routineStartDay()?.let { today >= it } ?: false
        val mode = if (started) MODE_WEEKLY else MODE_WAITING
        val prevMode = kv.get(KEY_MODE)?.value ?: MODE_ROTATION
        if (prevMode != mode) {
            if (prevMode != MODE_WAITING && prevMode != MODE_WEEKLY) tasks.archiveOpen(TaskType.ROTATION_TYPES + TaskType.ROUTINE_TYPES)
            kv.put(KvEntry(KEY_MODE, mode))
        }
        if (started) assignWeekly(today)
        val open = tasks.openParents().map { it.trackKey }.toSet()
        val now = Instant.ofEpochMilli(clock.millis())
        val due = db.mistakes().all().count { it.options.isNotEmpty() && Srs.isDue(it, now) }
        if (due > 0 && knobs.mistakeReviewPerDay > 0 && Tracks.REVIEW !in open) {
            val n = minOf(due, knobs.mistakeReviewPerDay)
            insertPlanned(today, listOf(PlannedTask(
                TaskType.REVIEW, Tracks.REVIEW, "", emptyList(), "Mistake review: ${com.maruf.bcsprostuti.core.Bn.bnCount(n)}",
                "Optional · won't stack if skipped", mandatory = false, cursorValue = null,
            )), startOrder = 900)
        }
        db.dayPlans().upsert(DayPlan(day = today, generatedAt = clock.millis()))
    }

    /** Assign every weekly track that is free today (idempotent; also used to top up after the queue is cleared). */
    private suspend fun assignWeekly(today: Long) {
        val c = db.content()
        val vocab = c.vocabList(WEEKLY_VOCAB_LIST).filter { !it.sample }
        UserEdits(db.kv(), c).applyAddedIdioms(WEEKLY_IDIOM_TOPIC) // idioms typed in by hand survive content imports
        val idioms = c.memoForTopic(WEEKLY_IDIOM_TOPIC)
        // Weekly reading uses only the "wk-" toc rows (one subject per week, each row carries its reading day in notes = "day=N").
        val dayRe = Regex("day=(\\d+)")
        val streams = c.tocChapters().filter { it.id.startsWith("wk-") }.groupBy { it.topicId!!.removePrefix("toc:") }
            .mapValues { (_, list) -> list.map { ChapterRef(it.id, it.title, it.pageStart, it.pageEnd, dayRe.find(it.notes)?.groupValues?.get(1)?.toIntOrNull()) } }
        val out = WeeklyEngine.plan(
            WeeklyInput(
                today = today, openTrackKeys = tasks.openParents().map { it.trackKey }.toSet(),
                tracks = db.tracks().all().associateBy { it.trackKey },
                vocabIds = vocab.map { it.id }, vocabWords = vocab.associate { it.id to it.word },
                idiomIds = idioms.map { it.id }, idiomTexts = idioms.associate { it.id to it.item }, streams = streams,
            ),
        )
        if (out.tasks.isNotEmpty()) insertPlanned(today, out.tasks, startOrder = tasks.parentsOnDay(today).size)
        db.tracks().upsertAll(out.trackUpdates)
    }

    suspend fun weeklyMode(): Boolean = kv.get(KEY_MODE)?.value == MODE_WEEKLY

    /**
     * অসমাপ্ত queue: mandatory tasks from earlier days that are still open. While it isn't empty, today's new tasks are
     * locked (user rule: clear the backlog first). Saturday: Friday's memorizing exam sits here until it's taken.
     */
    suspend fun backlog(today: Long): List<TaskEntity> = tasks.openParents().filter { it.createdDay < today && it.mandatory }

    private suspend fun insertPlanned(day: Long, planned: List<PlannedTask>, startOrder: Int) {
        planned.forEachIndexed { i, p ->
            val id = tasks.insert(
                TaskEntity(
                    type = p.type, trackKey = p.trackKey, ref = p.ref, items = p.items, title = p.title,
                    subtitle = p.subtitle, mandatory = p.mandatory, createdDay = day, cursorValue = p.cursorValue,
                    sortOrder = startOrder + i,
                ),
            )
            insertSubs(id, p, day)
        }
    }

    private suspend fun insertSubs(parentId: Long, p: PlannedTask, day: Long) {
        p.subtasks.forEachIndexed { j, s ->
            tasks.insert(
                TaskEntity(
                    parentId = parentId, type = TaskType.SUB, trackKey = p.trackKey, ref = s.ref, title = s.title,
                    mandatory = p.mandatory, createdDay = day, sortOrder = j,
                ),
            )
        }
    }

    /** The routine to follow today, or null (no routine set, not started yet, unknown id, or every slot finished). */
    private suspend fun activeRoutine(k: Knobs, today: Long, tracks: Map<String, TrackState>): RoutinePlan? {
        val start = k.routineStartDay() ?: return null
        if (today < start) return null
        val plan = routines.get(k.routineId) ?: return null
        val mode = "routine:${plan.doc.id}@${k.routineStart}"
        return plan // never "finishes": after the last day the slots wrap to Day 1
    }

    /** "সপ্তাহ ৩ · Day ৫" style position of the main slot, for the আজ header. */
    suspend fun routinePosition(): Pair<RoutinePlan, Int>? {
        val k = settings.current()
        val mode = kv.get(KEY_MODE)?.value ?: return null
        if (!mode.startsWith("routine:")) return null
        val plan = routines.get(k.routineId) ?: return null
        val open = tasks.openForTrack(Tracks.routine(RoutinePlan.SLOT_MAIN))
        val idx = open?.cursorValue ?: (db.tracks().get(Tracks.routine(RoutinePlan.SLOT_MAIN))?.cursor ?: 0)
        return plan to idx
    }

    /** True while a routine is chosen but its Day 1 hasn't been set / reached ("রুটিন শুরু করুন" card). */
    suspend fun routineWaiting(): Boolean {
        val k = settings.current()
        return k.routineId.isNotBlank() && (k.routineStartDay()?.let { today() < it } ?: true)
    }

    /** "রুটিন শুরু করুন": Day 1 = [day]. If that is today, today's list is rebuilt right away. */
    suspend fun startRoutine(day: Long) {
        settings.update { it.copy(routineStart = java.time.LocalDate.ofEpochDay(day).toString()) }
        if (day <= today()) rebuildToday()
    }

    /** Drop today's plan and untouched tasks, then plan today again (keeps anything already ticked). */
    suspend fun rebuildToday() {
        mutex.withLock {
            db.withTransaction {
                val today = today()
                val drop = tasks.parentsOnDay(today).filter { t ->
                    t.createdDay == today && t.status == TaskStatus.OPEN && tasks.children(t.id).none { it.status == TaskStatus.DONE }
                }
                if (drop.isNotEmpty()) tasks.deleteWithChildren(drop.map { it.id })
                db.dayPlans().delete(today)
            }
        }
        ensureToday()
    }

    /** "অগ্রগতি রিসেট": forget days, tasks, cursors and exam scores. Content, mistakes and settings stay. */
    suspend fun resetProgress() {
        mutex.withLock {
            db.withTransaction {
                tasks.clear(); db.dayPlans().clear(); db.tracks().clear(); db.exams().clear(); db.vocabProgress().clear()
                kv.removePrefix("plan.")
            }
        }
        ensureToday()
    }

    // ---------------- Ticking ----------------

    suspend fun setDone(taskId: Long, done: Boolean) = mutex.withLock {
        setDoneLocked(taskId, done)
        // Weekly mode: a cleared backlog task frees its track → give it today's task now.
        if (done && kv.get(KEY_MODE)?.value == MODE_WEEKLY) {
            val today = today()
            if (db.dayPlans().get(today) != null) db.withTransaction { assignWeekly(today) }
        }
    }

    private suspend fun setDoneLocked(taskId: Long, done: Boolean) {
        db.withTransaction {
            val today = today()
            val now = clock.millis()
            val t = tasks.get(taskId) ?: return@withTransaction
            suspend fun mark(x: TaskEntity, d: Boolean) {
                if ((x.status == TaskStatus.DONE) == d) return
                tasks.update(
                    x.copy(
                        status = if (d) TaskStatus.DONE else TaskStatus.OPEN,
                        doneDay = if (d) today else null,
                        doneAt = if (d) now else null,
                    ),
                )
            }
            if (t.parentId == null) {
                val wasDone = t.status == TaskStatus.DONE
                mark(t, done)
                tasks.children(t.id).forEach { mark(it, done) }
                if (wasDone != done) applyCursor(t, done)
            } else {
                mark(t, done)
                val parent = tasks.get(t.parentId) ?: return@withTransaction
                val allDone = tasks.children(parent.id).all { it.status == TaskStatus.DONE }
                val parentDone = parent.status == TaskStatus.DONE
                if (allDone != parentDone) {
                    mark(parent, allDone)
                    applyCursor(parent, allDone)
                }
            }
        }
    }

    private suspend fun applyCursor(task: TaskEntity, done: Boolean) {
        val cv = task.cursorValue ?: return
        if (task.type !in TaskType.CURSOR_ON_TICK) return
        val current = db.tracks().get(task.trackKey) ?: com.maruf.bcsprostuti.data.TrackState(task.trackKey)
        PlanEngine.cursorAfterStatusChange(current, cv, done)?.let { db.tracks().upsert(it) }
    }

    /** "ভাগ করুন": split a task without sub-tasks into page ranges (if known) or N equal parts. */
    suspend fun split(taskId: Long, parts: Int, pages: IntRange?) = mutex.withLock {
        db.withTransaction {
            val t = tasks.get(taskId) ?: return@withTransaction
            if (t.parentId != null || tasks.children(t.id).isNotEmpty()) return@withTransaction
            val subs = if (pages != null) {
                val size = ((pages.last - pages.first + 1) + parts - 1) / parts
                PlanEngine.splitPages(pages, over = 0, chunk = size.coerceAtLeast(1))
            } else PlanEngine.splitParts(parts)
            val planned = PlannedTask(t.type, t.trackKey, t.ref, emptyList(), t.title, t.subtitle, t.mandatory, null, subs)
            insertSubs(t.id, planned, t.createdDay)
            if (t.status == TaskStatus.DONE) {
                tasks.children(t.id).forEach {
                    tasks.update(it.copy(status = TaskStatus.DONE, doneDay = t.doneDay, doneAt = t.doneAt))
                }
            }
        }
    }

    // ---------------- Catch-up day ----------------

    /** Pauses today's new flexible tasks: removes untouched ones created today; they return tomorrow. */
    suspend fun startCatchUpToday(): Int = mutex.withLock {
        db.withTransaction {
            val today = today()
            val removable = tasks.parentsOnDay(today).filter { t ->
                t.createdDay == today && !t.mandatory && t.status == TaskStatus.OPEN &&
                    tasks.children(t.id).none { it.status == TaskStatus.DONE }
            }
            if (removable.isNotEmpty()) tasks.deleteWithChildren(removable.map { it.id })
            db.dayPlans().get(today)?.let { db.dayPlans().upsert(it.copy(catchUp = true)) }
            removable.size
        }
    }

    // ---------------- Close-out ----------------

    suspend fun pinForTomorrow(taskId: Long?) = mutex.withLock {
        db.withTransaction {
            val today = today()
            tasks.clearPins(today + 1)
            if (taskId != null) tasks.get(taskId)?.let { tasks.update(it.copy(pinnedDay = today + 1)) }
            kv.put(KvEntry(KEY_CLOSEOUT_DAY, today.toString()))
        }
    }

    suspend fun closeOutDoneFor(day: Long): Boolean = kv.get(KEY_CLOSEOUT_DAY)?.value?.toLongOrNull() == day

    // ---------------- Load balancing ----------------

    suspend fun loadSuggestion(records: Map<Long, DayRecord>, today: Long): LoadSuggestion? {
        val k = settings.current()
        val dismissedUntil = kv.get(KEY_LOAD_DISMISSED_UNTIL)?.value?.toLongOrNull() ?: Long.MIN_VALUE
        if (today <= dismissedUntil) return null
        if (!com.maruf.bcsprostuti.stats.Stats.keepsLeavingWork(records, today, k.loadBalanceDays)) return null
        val flexCount = configRepo.config.value.flexibleSubjects.size
        val fromSubjects = if (k.subjectsPerDay <= 0) flexCount else k.subjectsPerDay
        val toSubjects = (fromSubjects - if (fromSubjects > 3) 2 else 1).coerceAtLeast(1)
        val toItems = (k.memoItemsPerTask - 2).coerceAtLeast(5)
        if (toSubjects == fromSubjects && toItems == k.memoItemsPerTask) return null
        return LoadSuggestion(fromSubjects, toSubjects, k.memoItemsPerTask, toItems)
    }

    /** Only ever called after the user confirms. */
    suspend fun applyLoadSuggestion(s: LoadSuggestion) {
        settings.update { it.copy(subjectsPerDay = s.toSubjects, memoItemsPerTask = s.toItems) }
        dismissLoadSuggestion(days = 7)
    }

    suspend fun dismissLoadSuggestion(days: Int = 3) {
        kv.put(KvEntry(KEY_LOAD_DISMISSED_UNTIL, (today() + days).toString()))
    }

    // ---------------- History ----------------

    /** All days with a plan: finalized snapshots for past days, live numbers for today. */
    suspend fun history(): Map<Long, DayRecord> {
        val today = today()
        return db.dayPlans().all().associate { p ->
            p.day to if (p.finalized || p.day != today) {
                DayRecord(p.day, p.total, p.done, p.mandatoryTotal, p.mandatoryDone)
            } else record(today)
        }
    }

    suspend fun firstDay(): Long? = db.dayPlans().firstDay()

    companion object {
        const val KEY_LAST_PLANNED = "plan.lastPlannedDay"
        const val KEY_MODE = "plan.mode"
        const val KEY_ROUTINE_DONE = "plan.routineFinished"
        const val MODE_ROTATION = "rotation"
        const val MODE_WAITING = "waiting"
        const val MODE_WEEKLY = "weekly"
        const val WEEKLY_VOCAB_LIST = "wordsmart"
        const val WEEKLY_IDIOM_TOPIC = "idioms"
        const val KEY_CLOSEOUT_DAY = "plan.closeOutDay"
        const val KEY_LOAD_DISMISSED_UNTIL = "plan.loadSuggestionDismissedUntil"

        fun recordOf(day: Long, parents: List<TaskEntity>): DayRecord {
            fun doneOn(t: TaskEntity) = t.status == TaskStatus.DONE && t.doneDay == day
            val mandatory = parents.filter { it.mandatory }
            return DayRecord(
                day = day,
                total = parents.size,
                done = parents.count(::doneOn),
                mandatoryTotal = mandatory.size,
                mandatoryDone = mandatory.count(::doneOn),
            )
        }
    }
}