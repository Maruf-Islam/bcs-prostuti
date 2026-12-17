package com.maruf.bcsprostuti.weekly

import androidx.room.withTransaction
import com.maruf.bcsprostuti.core.DayClock
import com.maruf.bcsprostuti.data.AppDatabase
import com.maruf.bcsprostuti.data.EntryItem
import com.maruf.bcsprostuti.data.KvEntry
import com.maruf.bcsprostuti.data.MemoItem
import com.maruf.bcsprostuti.data.MistakeItem
import com.maruf.bcsprostuti.data.Question
import com.maruf.bcsprostuti.data.TaskEntity
import com.maruf.bcsprostuti.data.TaskStatus
import com.maruf.bcsprostuti.data.VocabWord
import com.maruf.bcsprostuti.exam.QuizBuilder
import com.maruf.bcsprostuti.exam.QuizQuestion
import com.maruf.bcsprostuti.mistakes.Srs
import com.maruf.bcsprostuti.plan.PlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.Locale
import kotlin.random.Random

/** Cumulative counters for the status bar and progress panel. */
data class Counters(
    val vocab: Int = 0, val idioms: Int = 0, val prepositions: Int = 0, val ows: Int = 0, val bangla: Int = 0,
    val chapters: Int = 0, val streak: Int = 0, val byKind: Map<String, Int> = emptyMap(),
)

/** One day's slice of a stacked track (Saturday → today), newest last. */
data class StackDay(val day: Long, val items: List<MemoEntry>, val isToday: Boolean)

/** Data behind the weekly-stack screens: typed entries, stacks, counters, the memorizing exam, revision, questions, prompts. */
class WeeklyRepository(
    private val db: AppDatabase,
    private val plan: PlanRepository,
    private val clock: DayClock,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val ids = ListSerializer(String.serializer())

    // ---------------- typed entries ----------------

    fun observeEntries(taskId: Long): Flow<List<EntryItem>> = db.entries().observeTask(taskId)
    fun observeAllEntries(): Flow<List<EntryItem>> = db.entries().observeAll()

    suspend fun addEntry(taskId: Long, term: String, answer: String, note: String = "") {
        val t = db.tasks().get(taskId) ?: return
        if (t.type != WType.INPUT || term.isBlank() || answer.isBlank()) return
        db.entries().insert(
            EntryItem(
                kind = t.ref, term = term.trim(), answer = answer.trim(), note = note.trim(), day = t.createdDay,
                weekStart = Week.start(t.createdDay), taskId = t.id, createdAt = clock.millis(),
            ),
        )
    }

    /** Bulk paste ([EntryParser]): returns how many were added. */
    suspend fun addEntries(taskId: Long, lines: List<EntryParser.Line>): Int {
        var n = 0
        for (l in lines) if (l.term.isNotBlank() && l.answer.isNotBlank()) { addEntry(taskId, l.term, l.answer, l.note); n++ }
        return n
    }

    suspend fun updateEntry(e: EntryItem) = db.entries().update(e)
    suspend fun deleteEntry(id: Long) = db.entries().delete(id)

    // ---------------- editing any item shown in a task / stack ----------------

    private val edits = UserEdits(db.kv(), db.content())

    private fun parseRef(ref: String): Triple<String, String, Long?> {
        val kind = ref.substringBefore(':')
        val rest = ref.substringAfter(':')
        return Triple(kind, rest.substringBefore('@'), rest.substringAfter('@', "").toLongOrNull())
    }

    /** Pre-filled fields for the edit dialog, or null if the item is gone. */
    suspend fun editTarget(ref: String): EditTarget? {
        val (kind, id, _) = parseRef(ref)
        return when (kind) {
            "vocab" -> db.content().vocabWords(listOf(id)).firstOrNull()?.let { w ->
                EditTarget(ref, "Edit word", listOf(
                    EditField("word", "Word", w.word, required = true),
                    EditField("meaningBn", "Meaning (Bangla)", w.meaningBn, required = true),
                    EditField("synonyms", "Synonyms (comma-separated)", w.synonyms.joinToString(", ")),
                    EditField("antonyms", "Antonyms (comma-separated)", w.antonyms.joinToString(", ")),
                ), "Remove from this task")
            }
            "memo" -> db.content().memoItems(listOf(id)).firstOrNull()?.let { m ->
                EditTarget(ref, "Edit item", listOf(
                    EditField("item", "Idiom / Phrase", m.item, required = true),
                    EditField("answer", "Meaning", m.answer, required = true),
                    EditField("extra", "English meaning / example", m.extra.orEmpty()),
                ), "Remove from this task")
            }
            "entry" -> id.toLongOrNull()?.let { db.entries().get(it) }?.let { e ->
                val d = EntryKind.def(e.kind)
                EditTarget(ref, "Edit — ${d.name}", listOf(
                    EditField("term", d.termLabel, e.term, required = true, hint = d.termHint),
                    EditField("answer", d.answerLabel, e.answer, required = true, hint = d.answerHint),
                    EditField("note", d.noteLabel, e.note, hint = d.noteHint),
                ), "Delete")
            }
            else -> null
        }
    }

    /** Save the dialog: typed entries in place; words/idioms through [UserEdits] so content imports keep the edit. */
    suspend fun saveEdit(ref: String, v: Map<String, String>): Boolean {
        val (kind, id, taskId) = parseRef(ref)
        fun f(k: String) = v[k].orEmpty().trim()
        when (kind) {
            "vocab" -> { if (f("word").isEmpty() || f("meaningBn").isEmpty()) return false
                val old = db.content().vocabWords(listOf(id)).firstOrNull()?.word
                edits.editVocab(id, VocabEdit(f("word"), f("meaningBn"), UserEdits.list(f("synonyms")), UserEdits.list(f("antonyms"))))
                renameInSubtitle(taskId, old, f("word")) }
            "memo" -> { if (f("item").isEmpty() || f("answer").isEmpty()) return false
                val old = db.content().memoItems(listOf(id)).firstOrNull()?.item
                edits.editMemo(id, MemoEdit(f("item"), f("answer"), f("extra")))
                renameInSubtitle(taskId, old, f("item")) }
            "entry" -> { val e = id.toLongOrNull()?.let { db.entries().get(it) } ?: return false
                if (f("term").isEmpty() || f("answer").isEmpty()) return false
                db.entries().update(e.copy(term = f("term"), answer = f("answer"), note = f("note"))) }
            else -> return false
        }
        return true
    }

    /** The vocab/idiom card lists the words in its subtitle: keep it in step with an edit. */
    private suspend fun renameInSubtitle(taskId: Long?, old: String?, new: String) {
        val t = taskId?.let { db.tasks().get(it) } ?: return
        if (old.isNullOrBlank() || old == new || !t.subtitle.contains(old)) return
        db.tasks().update(t.copy(subtitle = t.subtitle.replace(old, new)))
    }

    /** Delete: a typed entry is removed; a word/idiom is taken out of that day's task (the content row stays). */
    suspend fun deleteItem(ref: String) {
        val (kind, id, taskId) = parseRef(ref)
        when (kind) {
            "entry" -> id.toLongOrNull()?.let { db.entries().delete(it) }
            "vocab", "memo" -> {
                val t = taskId?.let { db.tasks().get(it) } ?: return
                val name = if (kind == "vocab") db.content().vocabWords(listOf(id)).firstOrNull()?.word else db.content().memoItems(listOf(id)).firstOrNull()?.item
                val sub = if (kind == "vocab" && name != null) t.subtitle.split(", ").filter { it != name }.joinToString(", ") else t.subtitle
                db.tasks().update(t.copy(items = t.items - id, subtitle = sub))
            }
        }
    }

    /**
     * "বদলান": give today's extra slot another topic from [EntryKind.EXTRAS]. Only while nothing was typed for it and that
     * topic's track is free (not in the অসমাপ্ত queue).
     */
    suspend fun swapBangla(taskId: Long, kind: String): Boolean = db.withTransaction {
        val t = db.tasks().get(taskId) ?: return@withTransaction false
        if (t.type != WType.INPUT || t.status != TaskStatus.OPEN || t.ref !in EntryKind.EXTRAS || kind !in EntryKind.EXTRAS || t.ref == kind) return@withTransaction false
        if (db.entries().forTask(taskId).isNotEmpty() || db.tasks().openForTrack(WTracks.input(kind)) != null) return@withTransaction false
        db.tasks().update(t.copy(ref = kind, trackKey = WTracks.input(kind), title = EntryKind.taskTitle(kind, extra = true)))
        val st = db.tracks().get(WTracks.input(kind)) ?: com.maruf.bcsprostuti.data.TrackState(WTracks.input(kind))
        db.tracks().upsert(st.copy(lastAssignedDay = t.createdDay))
        true
    }

    // ---------------- idioms typed in by hand ----------------

    /** Current idiom pool (built-in + user-added) for duplicate checking and progress counts in the Add-idioms sheet. */
    suspend fun idiomPool(): IdiomPoolInfo {
        edits.applyAddedIdioms(PlanRepository.WEEKLY_IDIOM_TOPIC)
        val all = db.content().memoForTopic(PlanRepository.WEEKLY_IDIOM_TOPIC)
        val keys = all.map { IdiomPool.key(it.item) }.filter { it.isNotEmpty() }.toSet()
        val doneIds = db.tasks().parentsOfTypeBetween(WType.IDIOM, 0, plan.today())
            .filter { it.status == TaskStatus.DONE }
            .flatMap { it.items }
            .toSet()
        return IdiomPoolInfo(keys = keys, total = all.size, memorized = all.count { it.id in doneIds })
    }

    /** Append fresh idioms after the built-in ones (saved in kv so content imports keep them); duplicates are skipped. */
    suspend fun addIdioms(lines: List<EntryParser.Line>): IdiomAddResult {
        edits.applyAddedIdioms(PlanRepository.WEEKLY_IDIOM_TOPIC)
        val existing = db.content().memoForTopic(PlanRepository.WEEKLY_IDIOM_TOPIC)
            .map { IdiomPool.key(it.item) }.filter { it.isNotEmpty() }.toSet()
        val split = IdiomPool.split(existing, lines)
        if (split.fresh.isNotEmpty()) {
            val prev = edits.addedIdioms()
            val nextNum = (prev.mapNotNull { it.id.removePrefix("idiom-user-").toIntOrNull() }.maxOrNull() ?: prev.size) + 1
            val toAdd = split.fresh.mapIndexed { i, l ->
                AddedIdiom(
                    id = "idiom-user-%04d".format(Locale.US, nextNum + i),
                    item = l.term.trim(),
                    answer = l.answer.trim(),
                    extra = l.note.trim(),
                )
            }
            edits.addIdioms(toAdd, PlanRepository.WEEKLY_IDIOM_TOPIC)
        }
        return IdiomAddResult(added = split.fresh.size, skipped = split.duplicates.map { it.term })
    }

    // ---------------- items & stacks ----------------

    private fun toVocabEntry(w: VocabWord, day: Long, taskId: Long) = MemoEntry(
        "vocab", w.word, VocabText.short(w.meaningBn), VocabText.extra(w), day, "vocab:${w.id}@$taskId",
        details = VocabText.more(w), rows = VocabText.rows(w),
        tag = w.pos.takeIf { it.isNotBlank() }?.let(VocabText::posName).orEmpty(),
    )

    private fun toIdiomEntry(m: MemoItem, day: Long, taskId: Long) = MemoEntry(
        "idiom", m.item, m.answer, m.extra.orEmpty(), day, "memo:${m.id}@$taskId",
        rows = IdiomText.rows(m.answer, m.extra.orEmpty()),
    )

    private suspend fun vocabItems(idList: List<String>, day: Long, taskId: Long): List<MemoEntry> {
        val words = db.content().vocabWords(idList).associateBy { it.id }
        // a card: word + one row each for meaning, বাংলা, synonyms, antonyms, example; a tap shows the rest (VocabText.more)
        return idList.mapNotNull { words[it] }.map { toVocabEntry(it, day, taskId) }
    }

    private suspend fun idiomItems(idList: List<String>, day: Long, taskId: Long): List<MemoEntry> {
        val items = db.content().memoItems(idList).associateBy { it.id }
        // same card as a word: Meaning / বাংলা / Note / Example rows (IdiomText)
        return idList.mapNotNull { items[it] }.map { toIdiomEntry(it, day, taskId) }
    }

    private fun entryItem(e: EntryItem) = MemoEntry(e.kind, e.term, e.answer, e.note, e.day, "entry:${e.id}")

    /** Everything memorized of [key] ("vocab", "idiom", or an [EntryKind]), newest first, for the counter-chip drawer. */
    suspend fun learned(key: String): List<MemoEntry> = when (key) {
        "vocab" -> {
            val tasks = db.tasks().parentsOfTypeBetween(WType.VOCAB, 0, plan.today())
                .filter { it.status == TaskStatus.DONE }
                .sortedWith(compareByDescending<TaskEntity> { it.createdDay }.thenByDescending { it.id })
            val words = tasks.flatMap { it.items }.distinct().chunked(500)
                .flatMap { db.content().vocabWords(it) }.associateBy { it.id }
            val seen = HashSet<String>()
            tasks.flatMap { t -> t.items.filter { seen.add(it) }.mapNotNull { words[it] }.map { toVocabEntry(it, t.createdDay, t.id) } }
        }
        "idiom" -> {
            val tasks = db.tasks().parentsOfTypeBetween(WType.IDIOM, 0, plan.today())
                .filter { it.status == TaskStatus.DONE }
                .sortedWith(compareByDescending<TaskEntity> { it.createdDay }.thenByDescending { it.id })
            val items = tasks.flatMap { it.items }.distinct().chunked(500)
                .flatMap { db.content().memoItems(it) }.associateBy { it.id }
            val seen = HashSet<String>()
            tasks.flatMap { t -> t.items.filter { seen.add(it) }.mapNotNull { items[it] }.map { toIdiomEntry(it, t.createdDay, t.id) } }
        }
        else -> db.entries().ofKind(key).asReversed().map(::entryItem)
    }

    /** The items a task covers (today's slice). */
    suspend fun itemsOf(t: TaskEntity): List<MemoEntry> = when (t.type) {
        WType.VOCAB -> vocabItems(t.items, t.createdDay, t.id)
        WType.IDIOM -> idiomItems(t.items, t.createdDay, t.id)
        WType.INPUT -> db.entries().forTask(t.id).map(::entryItem)
        else -> emptyList()
    }

    /** Saturday → this task's day for the same track: the stack shown in the drawer ("আজ" + earlier days). */
    suspend fun stack(taskId: Long): List<StackDay> {
        val t = db.tasks().get(taskId) ?: return emptyList()
        val from = Week.start(t.createdDay)
        val sameTrack = when (t.type) {
            WType.VOCAB, WType.IDIOM -> db.tasks().parentsOfTypeBetween(t.type, from, t.createdDay)
            WType.INPUT -> db.tasks().parentsOfTypeBetween(WType.INPUT, from, t.createdDay).filter { it.ref == t.ref }
            else -> listOf(t)
        }.filter { it.status != TaskStatus.ARCHIVED }.sortedBy { it.createdDay }
        return sameTrack.map { StackDay(it.createdDay, itemsOf(it), it.id == t.id) }
    }

    /** Everything memorized in the week starting [weekStart] (vocab, idioms, typed entries), in day order. */
    suspend fun weekItems(weekStart: Long): List<MemoEntry> {
        val to = weekStart + 6
        val out = mutableListOf<MemoEntry>()
        for (t in db.tasks().parentsOfTypeBetween(WType.VOCAB, weekStart, to).filter { it.status != TaskStatus.ARCHIVED }) out += vocabItems(t.items, t.createdDay, t.id)
        for (t in db.tasks().parentsOfTypeBetween(WType.IDIOM, weekStart, to).filter { it.status != TaskStatus.ARCHIVED }) out += idiomItems(t.items, t.createdDay, t.id)
        out += db.entries().week(weekStart).map(::entryItem)
        return out.sortedBy { it.day }
    }

    /** Distractor pools: kind → answers of everything known of that kind (content + all typed entries). */
    private suspend fun pools(): Map<String, List<String>> {
        val c = db.content()
        val out = HashMap<String, List<String>>()
        out["vocab"] = c.vocabListFull(PlanRepository.WEEKLY_VOCAB_LIST).map { VocabText.short(it.meaningBn) }
        out["idiom"] = c.memoForTopic(PlanRepository.WEEKLY_IDIOM_TOPIC).map { it.answer }
        db.entries().all().groupBy { it.kind }.forEach { (k, v) -> out[k] = v.map { it.answer } }
        return out
    }

    private suspend fun bankFor(subjects: List<String>): List<Question> = db.content().mcqForSubjects(subjects)

    // ---------------- memorizing exam (Friday night – Saturday) ----------------

    /** Week of the pending exam: the open exam task's week, else this week (Fri) / last week (Sat). */
    suspend fun examWeek(): Long {
        db.tasks().openForTrack(WTracks.EXAM)?.ref?.toLongOrNull()?.let { return it }
        val today = plan.today()
        return if (Week.phase(today) == Phase.FRIDAY || Week.phase(today) == Phase.REVISION) Week.start(today) else Week.start(today) - 7
    }

    /** One MCQ per memorized item of the week (−0.5 per wrong is applied by the quiz). */
    suspend fun buildExam(week: Long? = null): List<QuizQuestion> {
        val items = weekItems(week ?: examWeek())
        val bank = bankFor(listOf(MemoQuiz.ENGLISH, MemoQuiz.BANGLA))
        return MemoQuiz.build(items, bank, pools(), Random(clock.millis())).shuffled(Random(clock.millis() + 1))
    }

    // ---------------- Thursday revision & per-task questions ----------------

    /** subject → group → items (the revision hub). */
    suspend fun revision(weekStart: Long): Map<String, Map<String, List<MemoEntry>>> =
        weekItems(weekStart).groupBy { MemoQuiz.subjectOf(it.kind) }.mapValues { (_, v) -> v.groupBy { MemoQuiz.groupOf(it.kind) } }

    /** subject → group → typed entries only (for exporting user inputs to PDF). */
    suspend fun typedRevision(weekStart: Long): Map<String, Map<String, List<MemoEntry>>> =
        db.entries().week(weekStart).map(::entryItem)
            .groupBy { MemoQuiz.subjectOf(it.kind) }
            .mapValues { (_, v) -> v.groupBy { MemoQuiz.groupOf(it.kind) } }

    suspend fun weekCounts(weekStart: Long): Pair<Int, Int> =
        db.entries().week(weekStart).size to weekItems(weekStart).size

    suspend fun exportWeekPdf(
        context: android.content.Context,
        uri: android.net.Uri,
        weekStart: Long,
        includeAll: Boolean,
    ) {
        val groups = if (includeAll) revision(weekStart) else typedRevision(weekStart)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            WeeklyPdfExporter.write(context, weekStart, groups, includeAll, out)
        } ?: error("Could not open destination file")
    }

    /** Practice MCQs for a set of items: matching bank questions first (several per item if they exist), then generated ones. */
    suspend fun practiceFor(items: List<MemoEntry>): List<QuizQuestion> {
        if (items.isEmpty()) return emptyList()
        val rnd = Random(clock.millis())
        val bank = bankFor(items.map { MemoQuiz.subjectOf(it.kind) }.distinct())
        val used = HashSet<String>()
        val out = mutableListOf<QuizQuestion>()
        for (item in items) {
            repeat(2) { MemoQuiz.match(item, bank, used)?.let { used += it.id; out += MemoQuiz.fromBank(it, rnd) } }
        }
        out += MemoQuiz.build(items, bank, pools(), rnd, preferBank = false)
        return out.distinctBy { Srs.normKey(it.question) }
    }

    /** "প্রশ্ন" button: practice questions for a task (memorizing items, or the chapter's topic in the question bank). */
    suspend fun questionsFor(taskId: Long): List<QuizQuestion> {
        val t = db.tasks().get(taskId) ?: return emptyList()
        if (t.type != WType.READ) {
            val items = if (t.type in setOf(WType.VOCAB, WType.IDIOM, WType.INPUT)) stack(taskId).flatMap { it.items } else weekItems(t.ref.toLongOrNull() ?: Week.start(t.createdDay))
            return practiceFor(items).take(60)
        }
        val chapters = t.ref.split(',').map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull { db.content().chapter(it) }
        if (chapters.isEmpty()) return emptyList()
        val stream = chapters.first().topicId?.removePrefix("toc:") ?: WTracks.streamOf(t.trackKey)
        val subjectId = Reading.STREAM_SUBJECT[stream] ?: return emptyList()
        val subjectName = db.content().subjects().firstOrNull { it.id == subjectId }?.name ?: return emptyList()
        val metas = db.content().questionMeta().filter { it.subject == subjectName && it.confidence == "high" }
        val titles = chapters.map { MemoQuiz.norm(it.title) }.filter { it.isNotEmpty() }
        val tokens = chapters.flatMap { it.title.split(Regex("[\\s,/()&:;।—–-]+")) }
            .map { MemoQuiz.norm(it) }.filter { it.length >= 3 && it !in STOP }.distinct()
        val topics = metas.map { it.topic }.distinct().filter { topic ->
            val tn = MemoQuiz.norm(topic.substringAfter(": "))
            tn.length >= 2 && (titles.any { it.contains(tn) || tn.contains(it) } ||
                tokens.any { tok -> tn.split(" ").any { it == tok || (tok.length >= 5 && it.startsWith(tok.take(5))) } })
        }.toSet()
        val chosen = metas.filter { it.topic in topics }.map { it.id }
        val qs = chosen.chunked(500).flatMap { db.content().questionsByIds(it) }.filter { it.options.size >= 2 }
        val rnd = Random(clock.millis())
        return qs.shuffled(rnd).take(60).map { QuizBuilder.fromQuestion(it) }
    }

    // ---------------- counters ----------------

    suspend fun counters(streak: Int): Counters {
        val today = plan.today()
        fun done(list: List<TaskEntity>) = list.filter { it.status == TaskStatus.DONE }
        val vocab = done(db.tasks().parentsOfTypeBetween(WType.VOCAB, 0, today)).flatMap { it.items }.toSet().size
        val idioms = done(db.tasks().parentsOfTypeBetween(WType.IDIOM, 0, today)).flatMap { it.items }.toSet().size
        val entries = db.entries().all().groupingBy { it.kind }.eachCount()
        val chapters = done(db.tasks().parentsOfTypeBetween(WType.READ, 0, today)).size
        return Counters(
            vocab = vocab, idioms = idioms, prepositions = entries[EntryKind.PREP] ?: 0, ows = entries[EntryKind.OWS] ?: 0,
            bangla = EntryKind.BANGLA.sumOf { entries[it] ?: 0 }, chapters = chapters, streak = streak,
            byKind = entries,
        )
    }

    // ---------------- 5 daily wrong-question prompts ----------------

    /**
     * "3-minute bedtime recall": up to [n] cards from what was studied or missed TODAY — mistakes added or answered wrong
     * today first, then today's words / idioms / typed entries. Day boundary in the app's zone.
     */
    suspend fun bedtimeDeck(n: Int = 10, rnd: Random = Random(clock.millis())): List<MemoEntry> {
        val today = plan.today()
        val zone = java.time.ZoneId.of("Asia/Dhaka")
        fun isToday(iso: String?) = Srs.parse(iso)?.atZone(zone)?.toLocalDate()?.toEpochDay() == today
        val missed = db.mistakes().all()
            .filter { it.options.size >= 2 && (isToday(it.addedAt) || (isToday(it.lastReviewed) && it.streak == 0)) }
            .map { MemoEntry("mistake", it.question.replace(Regex("</?u>"), ""), it.answer, it.explanation.take(160), today) }
        val studied = db.tasks().dayList(today)
            .filter { it.createdDay == today && it.type in setOf(WType.VOCAB, WType.IDIOM, WType.INPUT) && it.status != TaskStatus.ARCHIVED }
            .flatMap { itemsOf(it) }
        return (missed.shuffled(rnd).take(n / 2 + 1) + studied.shuffled(rnd)).take(n).let { picked ->
            if (picked.size < n) (picked + missed.shuffled(rnd)).distinct().take(n) else picked
        }
    }

    /**
     * Today's 5 recall prompts from the mistake bank: due items first, then the most-missed; fixed for the day
     * (kv weekly.prompts.<day>) so the notifications and the আজ badge show the same five.
     */
    suspend fun dailyPrompts(dayArg: Long? = null, n: Int = 5): List<MistakeItem> {
        val day = dayArg ?: plan.today()
        val key = "weekly.prompts.$day"
        val all = db.mistakes().all().filter { it.options.size >= 2 }
        val byId = all.associateBy { it.id }
        db.kv().get(key)?.value?.let { stored ->
            val list = runCatching { json.decodeFromString(ids, stored) }.getOrNull().orEmpty().mapNotNull { byId[it] }
            if (list.isNotEmpty() || all.isEmpty()) return list
        }
        val now = Instant.ofEpochMilli(clock.millis())
        val rnd = Random(day)
        val due = all.filter { Srs.isDue(it, now) }.sortedByDescending { it.wrongCount }
        val rest = (all - due.toSet()).sortedWith(compareByDescending<MistakeItem> { it.wrongCount }.thenBy { it.lastReviewed ?: "" })
        val picked = (due.take(15).shuffled(rnd) + rest.take(15).shuffled(rnd)).distinctBy { it.id }.take(n)
        db.kv().put(KvEntry(key, json.encodeToString(ids, picked.map { it.id })))
        return picked
    }

    suspend fun promptsAnswered(dayArg: Long? = null): Set<String> =
        db.kv().get("weekly.prompts.done.${dayArg ?: plan.today()}")?.value?.let { runCatching { json.decodeFromString(ids, it) }.getOrNull() }.orEmpty().toSet()

    fun observePromptsAnswered(day: Long): Flow<KvEntry?> = db.kv().observe("weekly.prompts.done.$day")

    suspend fun markPromptAnswered(mistakeId: String, dayArg: Long? = null) {
        val day = dayArg ?: plan.today()
        val done = promptsAnswered(day) + mistakeId
        db.kv().put(KvEntry("weekly.prompts.done.$day", json.encodeToString(ids, done.toList())))
    }

    private companion object {
        val STOP = setOf("and", "the", "ও", "এবং", "সম্পর্কিত", "সংক্রান্ত", "অন্যান্য", "বিষয়", "বাংলা", "বাংলাদেশের", "সাহিত্যের", "যুগের")
    }
}
