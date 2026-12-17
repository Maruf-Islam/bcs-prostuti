package com.maruf.bcsprostuti.weekly

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.data.DayPlan
import com.maruf.bcsprostuti.data.EntryItem
import com.maruf.bcsprostuti.data.MistakeItem
import com.maruf.bcsprostuti.data.TaskEntity
import com.maruf.bcsprostuti.data.TaskStatus
import com.maruf.bcsprostuti.exam.QuizQuestion
import com.maruf.bcsprostuti.notes.SubjectNote
import com.maruf.bcsprostuti.plan.PlanRepository
import com.maruf.bcsprostuti.plan.TaskType
import com.maruf.bcsprostuti.settings.Knobs
import com.maruf.bcsprostuti.stats.DayRecord
import com.maruf.bcsprostuti.stats.Stats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

data class WRow(
    val task: TaskEntity,
    /** Today's task while the অসমাপ্ত queue isn't empty: can't be started yet. */
    val locked: Boolean,
    /** Typed entries so far (W_INPUT). */
    val entries: Int = 0,
    /** How many days late (backlog rows). */
    val age: Int = 0,
) {
    val done: Boolean get() = task.status == TaskStatus.DONE
    val target: Int get() = if (task.type == WType.INPUT) EntryKind.def(task.ref).perDay else task.items.size
}

/** One day of the Sat–Fri strip on Today. */
data class DayCell(val day: Long, val status: DayStatus)
enum class DayStatus { DONE, PARTIAL, MISSED, TODAY, FUTURE, NONE }

/** A day tapped in the week strip / month calendar (not today). */
data class DayPreview(val day: Long, val tasks: List<TaskEntity>, val plan: List<String>)

data class WeeklyUi(
    val day: Long,
    val date: LocalDate,
    val phase: Phase,
    val waiting: Boolean,
    val backlog: List<WRow>,
    val memorize: List<WRow>,
    val reading: List<WRow>,
    /** Thursday's revision hub / Friday's exam (today's), if any. */
    val hero: WRow?,
    val others: List<WRow>,
    val total: Int,
    val done: Int,
    val mandatoryComplete: Boolean = false,
    val counters: Counters,
    val promptsTotal: Int,
    val promptsOpen: Int,
    val examDaysLeft: Long?,
    val examOpen: Boolean,
    val consistency: Pair<Int, Int>,
    val week: List<DayCell> = emptyList(),
    val subjectNoteCounts: Map<String, Int> = emptyMap(),
) {
    val weekStart: Long get() = Week.start(day)
    val allDone: Boolean get() = mandatoryComplete && backlog.isEmpty()
    fun readNoteCount(task: TaskEntity): Int {
        val stream = WTracks.streamOf(task.trackKey)
        val subjectId = Reading.STREAM_SUBJECT[stream] ?: stream
        return subjectNoteCounts[subjectId] ?: 0
    }
}

/** Sheets/drawers that slide up over আজ. */
sealed interface WSheet {
    data class Input(val task: TaskEntity) : WSheet
    data class Stack(val task: TaskEntity, val days: List<StackDay>) : WSheet
    data class Questions(val title: String, val questions: List<QuizQuestion>) : WSheet
    data class Prompts(val items: List<MistakeItem>, val answered: Set<String>) : WSheet
    data class ReadNote(val task: TaskEntity, val subjectId: String, val stream: String, val chapterTitle: String) : WSheet
    /** A counter chip tapped: everything memorized of that kind. */
    data class Learned(val key: String, val title: String, val items: List<MemoEntry>) : WSheet
    data class AddIdioms(val pool: IdiomPoolInfo, val lastAdded: Int = 0, val lastSkipped: List<String> = emptyList()) : WSheet
}

@OptIn(ExperimentalCoroutinesApi::class)
class WeeklyTodayViewModel(private val c: AppContainer) : ViewModel() {
    private val today = MutableStateFlow<Long?>(null)
    private val refresh = MutableStateFlow(0)
    val sheet = MutableStateFlow<WSheet?>(null)
    /** The item being edited (dialog over the sheet). */
    val editing = MutableStateFlow<EditTarget?>(null)
    val message = MutableStateFlow<String?>(null)
    private val clockTick = flow {
        while (true) { emit(c.clock.millis()); delay(60_000) }
    }

    init {
        // opened from a recall notification → show today's 5 prompts
        viewModelScope.launch { c.openPrompts.collect { if (it) { c.openPrompts.value = false; openPrompts() } } }
        viewModelScope.launch { c.openRecall.collect { if (it) { c.openRecall.value = false; openRecall() } } }
        viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                val t = c.plan.today()
                if (today.value != t) {
                    c.routineTick()
                    today.value = c.plan.today()
                }
                delay(30_000)
            }
        }
    }

    private data class Env(val knobs: Knobs, val now: Long, val notes: List<SubjectNote>)

    val ui: StateFlow<WeeklyUi?> = today.filterNotNull().flatMapLatest { day ->
        combine(
            c.db.tasks().observeDay(day),
            c.db.dayPlans().observeAll(),
            c.db.entries().observeWeek(Week.start(day)),
            c.weekly.observePromptsAnswered(day),
            combine(c.settings.knobs, clockTick, c.subjectNotes.observeAll(), refresh) { k, now, notes, _ -> Env(k, now, notes) },
        ) { tasks, plans, entries, _, env -> build(day, tasks, plans, entries, env.knobs, env.now, env.notes) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private suspend fun build(
        day: Long, all: List<TaskEntity>, plans: List<DayPlan>, entries: List<EntryItem>,
        k: Knobs, now: Long, subjectNotes: List<SubjectNote>,
    ): WeeklyUi {
        // entries for backlog tasks of earlier weeks aren't in this week's flow: count them directly
        val byTask = entries.groupingBy { it.taskId }.eachCount().toMutableMap()
        val parents = all.filter { it.parentId == null && it.status != TaskStatus.ARCHIVED }
        val backlogTasks = parents.filter { it.createdDay < day && it.status == TaskStatus.OPEN && it.mandatory }
        for (t in backlogTasks) if (t.type == WType.INPUT && t.id !in byTask) byTask[t.id] = c.db.entries().forTask(t.id).size
        val locked = backlogTasks.isNotEmpty()
        fun row(t: TaskEntity, lock: Boolean) = WRow(t, lock && t.status == TaskStatus.OPEN, byTask[t.id] ?: 0, (day - t.createdDay).toInt())
        val todays = parents.filter { it.createdDay >= day }
        val order = compareBy<WRow> { it.done }.thenBy { it.task.sortOrder }
        val memorize = todays.filter { it.type in setOf(WType.VOCAB, WType.IDIOM, WType.INPUT) }.map { row(it, locked) }.sortedWith(order)
        val reading = todays.filter { it.type == WType.READ }.map { row(it, locked) }.sortedWith(order)
        val hero = todays.firstOrNull { it.type == WType.REVISION || it.type == WType.EXAM }?.let { row(it, locked) }
        val others = todays.filter { it.type !in WType.ALL }.map { row(it, false) }.sortedWith(order)
        val backlog = backlogTasks.sortedWith(compareBy<TaskEntity> { it.type != WType.EXAM }.thenBy { it.createdDay }.thenBy { it.sortOrder })
            .map { row(it, false) }

        val record = PlanRepository.recordOf(day, parents)
        val records = HashMap<Long, DayRecord>()
        plans.filter { it.finalized }.forEach { records[it.day] = DayRecord(it.day, it.total, it.done, it.mandatoryTotal, it.mandatoryDone) }
        records[day] = record
        val firstDay = plans.minOfOrNull { it.day } ?: day
        val streak = Stats.streak(records, day, firstDay)
        val week = (0L..6L).map { Week.start(day) + it }.map { d ->
            val r = records[d]
            DayCell(d, when {
                d == day -> if (r != null && r.complete) DayStatus.DONE else DayStatus.TODAY
                d > day -> DayStatus.FUTURE
                r == null || r.total == 0 -> DayStatus.NONE
                r.complete -> DayStatus.DONE
                r.done > 0 -> DayStatus.PARTIAL
                else -> DayStatus.MISSED
            })
        }

        val prompts = c.weekly.dailyPrompts(day)
        val answered = c.weekly.promptsAnswered(day)
        val localNow = Instant.ofEpochMilli(now).atZone(k.zone()).toLocalTime()
        val examTask = (backlog + listOfNotNull(hero)).firstOrNull { it.task.type == WType.EXAM }
        val examOpen = examTask != null && (examTask.task.createdDay < day || !localNow.isBefore(EXAM_OPENS))
        return WeeklyUi(
            day = day, date = LocalDate.ofEpochDay(day), phase = Week.phase(day), waiting = c.plan.routineWaiting(),
            backlog = backlog, memorize = memorize, reading = reading, hero = hero, others = others,
            total = record.total, done = record.done, mandatoryComplete = record.complete, counters = c.weekly.counters(streak),
            promptsTotal = prompts.size, promptsOpen = prompts.count { it.id !in answered },
            examDaysLeft = k.exam()?.let { it.toEpochDay() - day }, examOpen = examOpen,
            consistency = Stats.consistency(records, day, firstDay),
            week = week,
            subjectNoteCounts = subjectNotes.groupingBy { it.subjectId }.eachCount(),
        )
    }

    private fun act(block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) { block(); refresh.value++ }
    }

    fun toggle(row: WRow) = act {
        when {
            row.locked -> message.value = "Clear the unfinished tasks first — then today's tasks unlock."
            row.task.type == WType.INPUT && !row.done && row.entries == 0 -> sheet.value = WSheet.Input(row.task)
            row.task.type == WType.EXAM && !row.done -> message.value = "It ticks itself when you take the exam."
            else -> c.plan.setDone(row.task.id, !row.done)
        }
    }

    fun complete(taskId: Long) = act { c.plan.setDone(taskId, true); sheet.value = null }

    fun openInput(t: TaskEntity) { sheet.value = WSheet.Input(t) }
    fun openLearned(key: String, title: String) = act { sheet.value = WSheet.Learned(key, title, c.weekly.learned(key)) }
    fun showCards(title: String, items: List<MemoEntry>) { cards.value = title to items }
    fun openAddIdioms() = act { sheet.value = WSheet.AddIdioms(c.weekly.idiomPool()) }
    fun addIdioms(lines: List<EntryParser.Line>) = act {
        val r = c.weekly.addIdioms(lines)
        sheet.value = WSheet.AddIdioms(c.weekly.idiomPool(), r.added, r.skipped)
        message.value = com.maruf.bcsprostuti.core.Bn.show(
            "${com.maruf.bcsprostuti.core.Bn.num(r.added)} added" + if (r.skipped.isNotEmpty()) " · ${com.maruf.bcsprostuti.core.Bn.num(r.skipped.size)} already existed" else "",
        )
    }
    fun openStack(t: TaskEntity) = act { sheet.value = WSheet.Stack(t, c.weekly.stack(t.id)) }
    fun openQuestions(t: TaskEntity) = act {
        val qs = c.weekly.questionsFor(t.id)
        if (qs.isEmpty()) message.value = "No matching questions in the bank yet."
        else sheet.value = WSheet.Questions(com.maruf.bcsprostuti.core.Bn.task(t.title), qs)
    }
    fun openPrompts() = act {
        val p = c.weekly.dailyPrompts()
        if (p.isEmpty()) message.value = "No mistakes yet."
        else sheet.value = WSheet.Prompts(p, c.weekly.promptsAnswered())
    }
    fun openReadNote(t: TaskEntity) = act {
        val stream = WTracks.streamOf(t.trackKey)
        val subjectId = Reading.STREAM_SUBJECT[stream] ?: stream
        val chapterTitle = c.db.content().chapter(t.ref.substringBefore(','))?.title
            ?: t.subtitle.substringAfter(": ", "").substringBefore(" · p.").trim()
        sheet.value = WSheet.ReadNote(t, subjectId, stream, chapterTitle)
    }
    fun observeSubjectNotes(subjectId: String) = c.subjectNotes.observeSubject(subjectId)
    fun saveSubjectNote(id: String, subjectId: String, stream: String, chapter: String, title: String, body: String, day: Long) = act {
        if (body.isBlank()) { message.value = "Write something before saving."; return@act }
        c.subjectNotes.save(SubjectNote(id = id, subjectId = subjectId, stream = stream, chapter = chapter, title = title, body = body, day = day))
        message.value = if (id.isBlank()) "Note saved" else "Note updated"
    }
    fun deleteSubjectNote(id: String) = act {
        c.subjectNotes.delete(id)
        message.value = "Note deleted"
    }

    val pdfCounts = MutableStateFlow<Triple<Long, Int, Int>?>(null)
    fun requestWeekPdf(weekStart: Long) = viewModelScope.launch(Dispatchers.IO) {
        val (typed, all) = c.weekly.weekCounts(weekStart)
        pdfCounts.value = Triple(weekStart, typed, all)
    }
    fun dismissWeekPdf() { pdfCounts.value = null }
    fun exportWeekPdf(context: android.content.Context, uri: android.net.Uri, weekStart: Long, includeAll: Boolean) =
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { c.weekly.exportWeekPdf(context, uri, weekStart, includeAll) }
                .onSuccess { message.value = "PDF saved" }
                .onFailure { message.value = "PDF export failed: ${it.message}" }
        }
    fun closeSheet() { sheet.value = null }

    /** Flashcard deck over আজ: a task's whole stack, or the bedtime recall deck. */
    val cards = MutableStateFlow<Pair<String, List<MemoEntry>>?>(null)
    fun openCards(t: TaskEntity) = act {
        val items = c.weekly.stack(t.id).flatMap { it.items }
        if (items.isEmpty()) message.value = "Nothing to review yet — write some items first." else cards.value = com.maruf.bcsprostuti.core.Bn.task(t.title) to items
    }
    fun openRecall() = act {
        val deck = c.weekly.bedtimeDeck()
        if (deck.isEmpty()) message.value = "Nothing studied or missed today yet." else cards.value = "3-minute bedtime recall" to deck
    }
    fun closeCards() { cards.value = null }

    fun entries(taskId: Long) = c.weekly.observeEntries(taskId)
    fun addEntry(taskId: Long, term: String, answer: String, note: String) = act { c.weekly.addEntry(taskId, term, answer, note) }
    fun addBulk(taskId: Long, lines: List<EntryParser.Line>) = act {
        val n = c.weekly.addEntries(taskId, lines)
        message.value = com.maruf.bcsprostuti.core.Bn.show("${com.maruf.bcsprostuti.core.Bn.num(n)} added")
    }

    // ---- edit any item (typed entry, word, idiom) ----
    fun openEdit(ref: String) = act {
        val t = c.weekly.editTarget(ref)
        if (t == null) message.value = "That item no longer exists." else editing.value = t
    }
    fun closeEdit() { editing.value = null }
    fun saveEdit(ref: String, values: Map<String, String>) = act {
        if (c.weekly.saveEdit(ref, values)) { editing.value = null; reloadStack() }
        else message.value = "The first two fields can't be empty."
    }
    fun deleteItem(ref: String) = act { c.weekly.deleteItem(ref); editing.value = null; reloadStack() }

    /** The stack drawer holds a snapshot: rebuild it after an edit so the change shows at once. */
    private suspend fun reloadStack() {
        (sheet.value as? WSheet.Stack)?.let { s -> sheet.value = WSheet.Stack(s.task, c.weekly.stack(s.task.id)) }
        (sheet.value as? WSheet.Learned)?.let { s -> sheet.value = s.copy(items = c.weekly.learned(s.key)) }
    }
    fun deleteEntry(id: Long) = act { c.weekly.deleteEntry(id) }
    fun swap(task: TaskEntity, kind: String) = act {
        if (c.weekly.swapBangla(task.id, kind)) sheet.value = null
        else message.value = "Can't swap — something is written already, or that topic is in the unfinished list."
    }

    fun answer(q: QuizQuestion, chosen: String) = act { c.exams.recordTap(q, chosen, "Task questions") }
    fun answerPrompt(m: MistakeItem, chosen: String) = act {
        c.exams.recordTap(com.maruf.bcsprostuti.exam.QuizBuilder.fromMistake(m), chosen, "Today's 5 mistakes")
        c.weekly.markPromptAnswered(m.id)
    }

    fun start(inDays: Int) = act {
        val today = c.plan.today()
        val day = if (inDays < 0) today + ((Week.start(today) + 7) - today) else today + inDays
        c.plan.startRoutine(day)
    }

    fun messageShown() { message.value = null }

    // ---- week strip / month calendar preview ----
    val preview = MutableStateFlow<DayPreview?>(null)

    /** Show [day]'s routine: its tasks if it has any (past), else what the weekly routine plans for it (future). */
    fun previewDay(day: Long) = act {
        val today = c.plan.today()
        if (day == today) { preview.value = null; return@act }
        val tasks = c.db.tasks().dayList(day).filter { it.parentId == null && it.status != TaskStatus.ARCHIVED && it.createdDay <= day }
        preview.value = DayPreview(day, if (day < today) tasks else emptyList(), planFor(day))
    }
    fun backToToday() { preview.value = null }

    private fun planFor(day: Long): List<String> = when (Week.phase(day)) {
        Phase.REVISION -> listOf("Thursday Revision Hub — revise the whole week with matching MCQs", "Clear any unfinished tasks")
        Phase.FRIDAY -> listOf("Clear unfinished tasks by day", "Memorizing exam opens at 6 PM (−0.5 per wrong)")
        Phase.STUDY -> listOf("5 new Word Smart words + stack", "15 idioms & phrases + stack") +
            EntryKind.DAILY.map { "${EntryKind.def(it).perDay} × ${EntryKind.def(it).name} (write them)" } +
            listOfNotNull(EntryKind.extraFor(Week.studyIndex(day), Week.number(day))?.let { "Extra: ${EntryKind.def(it).perDay} × ${EntryKind.def(it).name}" }) +
            listOf("Reading: this week's subject — the day's sub-indexes")
    }

    companion object {
        /** "Friday night": the memorizing exam opens at this local time on Friday. */
        val EXAM_OPENS: LocalTime = LocalTime.of(18, 0)
        val MEMO_TYPES = setOf(WType.VOCAB, WType.IDIOM, WType.INPUT)
        @Suppress("unused") val REVIEW = TaskType.REVIEW
    }
}