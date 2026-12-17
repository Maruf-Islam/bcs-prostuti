package com.maruf.bcsprostuti.plan

import com.maruf.bcsprostuti.content.AppConfig
import com.maruf.bcsprostuti.content.RoutinePlan
import com.maruf.bcsprostuti.content.TopicDef
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.data.TrackState
import com.maruf.bcsprostuti.settings.Knobs
import java.time.LocalDate

object TaskType {
    const val VOCAB = "VOCAB"
    const val MEMO = "MEMO"
    const val GRAMMAR = "GRAMMAR"
    const val LITERATURE = "LITERATURE"
    const val CHAPTER = "CHAPTER"
    const val SUB = "SUB"
    /** One slot of a day-by-day routine (main / math / bangla / vocab / extra). */
    const val ROUTINE = "ROUTINE"
    /** Friday weekly exam (opens the quiz). */
    const val EXAM = "EXAM"
    /** Daily mistake-bank review (opens the quiz). */
    const val REVIEW = "REVIEW"

    /** Types whose track cursor advances only when the task is ticked. */
    val CURSOR_ON_TICK = setOf(GRAMMAR, LITERATURE, CHAPTER, ROUTINE, com.maruf.bcsprostuti.weekly.WType.READ)
    val ROTATION_TYPES = listOf(VOCAB, MEMO, GRAMMAR, LITERATURE, CHAPTER)
    val ROUTINE_TYPES = listOf(ROUTINE)
}

object Tracks {
    const val VOCAB = "vocab"
    const val GRAMMAR = "grammar"
    const val LIT_BN = "lit:bn"
    const val LIT_EN = "lit:en"
    const val FLEX_ROTATION = "flex-rotation"
    const val WEEKLY_EXAM = "exam:weekly"
    const val REVIEW = "mistake:review"
    fun routine(slot: String) = "r:$slot"
    fun memo(topicId: String) = "memo:$topicId"
    fun subject(subjectId: String) = "subject:$subjectId"
}

/** [day] = reading day 1..5 of the weekly routine (toc row notes "day=N"); null for other toc rows. */
data class ChapterRef(val id: String, val title: String, val pageStart: Int?, val pageEnd: Int?, val day: Int? = null)

/** Memo item ids for a topic: real items win; samples are only used while no real item exists. */
data class MemoPool(val real: List<String>, val sample: List<String>) {
    val usesSample: Boolean get() = real.isEmpty()
    val ids: List<String> get() = if (real.isEmpty()) sample else real
}

data class PlanInput(
    val today: Long,
    val knobs: Knobs,
    val config: AppConfig,
    /** trackKeys of parent tasks that are still OPEN (carried over or created earlier today). */
    val openTrackKeys: Set<String>,
    val tracks: Map<String, TrackState>,
    val vocabRealIds: List<String> = emptyList(),
    val vocabSampleIds: List<String> = emptyList(),
    val vocabWords: Map<String, String> = emptyMap(),
    /** Review order for when the active list is exhausted (most-missed, then oldest first). */
    val vocabReviewOrder: List<String> = emptyList(),
    val memoItems: Map<String, MemoPool> = emptyMap(),
    /** subjectId -> chapters in book order. */
    val chapters: Map<String, List<ChapterRef>> = emptyMap(),
    /** topicId -> recent exam accuracy 0..1 (Phase 3). */
    val topicScores: Map<String, Double> = emptyMap(),
    val catchUp: Boolean = false,
    /** Non-null = routine mode: the day is built from this plan instead of the rotation (Section 3). */
    val routine: RoutinePlan? = null,
    /** Mistake-bank items due for review today. */
    val dueMistakes: Int = 0,
    /** false = a routine is chosen but not started yet: no daily study tasks until the user taps "শুরু করুন". */
    val rotation: Boolean = true,
)

data class PlannedSub(val title: String, val ref: String = "")

data class PlannedTask(
    val type: String,
    val trackKey: String,
    val ref: String,
    val items: List<String>,
    val title: String,
    val subtitle: String,
    val mandatory: Boolean,
    val cursorValue: Int?,
    val subtasks: List<PlannedSub> = emptyList(),
)

data class PlanOutput(val tasks: List<PlannedTask>, val trackUpdates: List<TrackState>)

/**
 * Builds one day's NEW tasks (Section 3 of the spec). Pure: no Android, no DB, no clock.
 *
 * Core rule: every "track" (vocab, each memo topic, grammar, literature, each subject) has at most
 * one open task. An unticked task is carried over as বকেয়া and fills that track's slot, so days
 * can't silently pile up and a subject's cursor stays on the unfinished chapter.
 */
object PlanEngine {

    fun plan(input: PlanInput): PlanOutput {
        val k = input.knobs.sanitized()
        val cfg = input.config
        val updates = LinkedHashMap<String, TrackState>()
        fun state(key: String) = updates[key] ?: input.tracks[key] ?: TrackState(key)
        fun open(key: String) = key in input.openTrackKeys
        val out = mutableListOf<PlannedTask>()

        // ---- Routine mode: one task per slot, each slot its own track (cursor moves on tick) ----
        input.routine?.let { plan ->
            for (slot in RoutinePlan.SLOTS) {
                val key = Tracks.routine(slot)
                if (open(key)) continue
                val st = state(key)
                if (plan.size == 0) continue
                if (plan.slotText(st.cursor % plan.size, slot) == null) {
                    // Nothing in this slot today (e.g. no Extra on Day 7): step over it so the slots stay aligned.
                    updates[key] = st.copy(cursor = st.cursor + 1, lastAssignedDay = input.today)
                    continue
                }
                out += routineTask(plan, st.cursor, slot, k)
                updates[key] = st.copy(lastAssignedDay = input.today)
            }
        }

        if (input.routine == null && input.rotation) {
        // ---- A. Vocabulary (mandatory) ----
        if (!open(Tracks.VOCAB) && k.vocabPerDay > 0) {
            val useSample = input.vocabRealIds.isEmpty()
            val ids = if (useSample) input.vocabSampleIds else input.vocabRealIds
            if (ids.isNotEmpty()) {
                val key = if (useSample) "${Tracks.VOCAB}:sample" else Tracks.VOCAB
                val st = state(key)
                val start = st.cursor.coerceIn(0, ids.size)
                val fresh = ids.subList(start, minOf(ids.size, start + k.vocabPerDay))
                val need = k.vocabPerDay - fresh.size
                val idSet = ids.toHashSet()
                val review = if (need > 0) {
                    input.vocabReviewOrder.filter { it in idSet && it !in fresh }.take(need)
                } else emptyList()
                val chosen = fresh + review
                updates[key] = st.copy(cursor = start + fresh.size, lastAssignedDay = input.today)
                val title = when {
                    review.isEmpty() -> "Vocabulary: ${Bn.bnCount(fresh.size)} new words"
                    fresh.isEmpty() -> "Vocabulary review: ${Bn.bnCount(review.size)} words"
                    else -> "Vocabulary: ${Bn.bnCount(fresh.size)} new + ${Bn.bnCount(review.size)} review"
                }
                out += PlannedTask(
                    type = TaskType.VOCAB, trackKey = Tracks.VOCAB, ref = if (useSample) "sample" else "",
                    items = chosen, title = title,
                    subtitle = chosen.mapNotNull { input.vocabWords[it] }.joinToString(", "),
                    mandatory = true, cursorValue = null,
                )
            }
        }

        // ---- B. মুখস্থভিত্তিক topics (mandatory): pick N, least-recently-assigned first, weak topics sooner ----
        val pool = cfg.memoTopics
        val openMemo = pool.count { open(Tracks.memo(it.id)) }
        val memoSlots = (k.memoTopicsPerDay - openMemo).coerceAtLeast(0)
        if (memoSlots > 0) {
            fun priority(t: TopicDef): Double {
                val last = state(Tracks.memo(t.id)).lastAssignedDay
                val since = if (last == null) 1_000_000.0 else (input.today - last).toDouble()
                val score = input.topicScores[t.id]
                val bonus = if (score != null && score < k.weakScoreThreshold) (k.weakScoreThreshold - score) * 10.0 else 0.0
                return since + bonus
            }
            val picked = pool.withIndex()
                .filter { !open(Tracks.memo(it.value.id)) }
                .sortedWith(compareByDescending<IndexedValue<TopicDef>> { priority(it.value) }.thenBy { it.index })
                .take(memoSlots)
                .sortedBy { it.index }
            for ((_, topic) in picked) {
                val memoPool = input.memoItems[topic.id] ?: MemoPool(emptyList(), emptyList())
                val itemKey = if (memoPool.usesSample) Tracks.memo(topic.id) + ":sample" else Tracks.memo(topic.id)
                val (chosen, newCursor) = takeWrapping(memoPool.ids, state(itemKey).cursor, k.memoItemsPerTask)
                updates[itemKey] = state(itemKey).copy(cursor = newCursor)
                updates[Tracks.memo(topic.id)] = state(Tracks.memo(topic.id)).copy(lastAssignedDay = input.today)
                val n = if (chosen.isEmpty()) k.memoItemsPerTask else chosen.size
                out += PlannedTask(
                    type = TaskType.MEMO, trackKey = Tracks.memo(topic.id), ref = topic.id, items = chosen,
                    title = topic.name,
                    subtitle = if (chosen.isEmpty()) "No content yet — memorize ${Bn.bnCount(n)} from the book"
                    else "${Bn.bnCount(n)} items + self-test",
                    mandatory = true, cursorValue = null,
                    subtasks = listOf(
                        PlannedSub("Memorize (${Bn.bnCount(n)})", "learn"),
                        PlannedSub("Self-test", "exam"),
                    ),
                )
            }
        }

        // ---- C. English grammar (mandatory): one topic per day, cursor moves on tick ----
        val grammar = cfg.grammarTopics
        if (!open(Tracks.GRAMMAR) && grammar.isNotEmpty()) {
            val st = state(Tracks.GRAMMAR)
            val topic = grammar[st.cursor % grammar.size]
            val revision = st.cursor >= grammar.size
            updates[Tracks.GRAMMAR] = st.copy(lastAssignedDay = input.today)
            out += PlannedTask(
                type = TaskType.GRAMMAR, trackKey = Tracks.GRAMMAR, ref = topic.id, items = emptyList(),
                title = "English Grammar: ${topic.name}",
                subtitle = "Read notes + past BCS questions" + if (revision) " · review" else "",
                mandatory = true, cursorValue = st.cursor,
                subtasks = listOf(PlannedSub("Read notes", "read"), PlannedSub("Past BCS questions", "exam")),
            )
        }

        // ---- D. Literature (mandatory): one period per day, alternating বাংলা / English ----
        if (!open(Tracks.LIT_BN) && !open(Tracks.LIT_EN)) {
            val bn = cfg.literature.bangla
            val en = cfg.literature.english
            val side = when {
                bn.isEmpty() && en.isEmpty() -> null
                bn.isEmpty() -> "en"
                en.isEmpty() -> "bn"
                !cfg.literature.alternate -> if (state(Tracks.LIT_BN).cursor < bn.size) "bn" else "en"
                else -> {
                    val b = state(Tracks.LIT_BN).lastAssignedDay
                    val e = state(Tracks.LIT_EN).lastAssignedDay
                    when {
                        b == null -> "bn"
                        e == null -> "en"
                        b <= e -> "bn"
                        else -> "en"
                    }
                }
            }
            if (side != null) {
                val key = if (side == "bn") Tracks.LIT_BN else Tracks.LIT_EN
                val list = if (side == "bn") bn else en
                val st = state(key)
                val period = list[st.cursor % list.size]
                val revision = st.cursor >= list.size
                updates[key] = st.copy(lastAssignedDay = input.today)
                out += PlannedTask(
                    type = TaskType.LITERATURE, trackKey = key, ref = period.id, items = emptyList(),
                    title = (if (side == "bn") "Bangla literature: " else "English Literature: ") + period.name,
                    subtitle = "Read notes + era test" + if (revision) " · review" else "",
                    mandatory = true, cursorValue = st.cursor,
                    subtasks = listOf(PlannedSub("Read notes", "read"), PlannedSub("Era test", "exam")),
                )
            }
        }

        // ---- E + F. Flexible subjects (paused on a catch-up day) ----
        if (!input.catchUp) {
            fun chapterTask(sid: String): PlannedTask {
                val subj = cfg.subject(sid)
                val name = subj?.short ?: sid
                val key = Tracks.subject(sid)
                val st = state(key)
                val chs = input.chapters[sid].orEmpty()
                updates[key] = st.copy(lastAssignedDay = input.today)
                if (chs.isEmpty()) {
                    return PlannedTask(
                        type = TaskType.CHAPTER, trackKey = key, ref = "", items = emptyList(),
                        title = "$name: chapter ${Bn.bnNum(st.cursor + 1)}",
                        subtitle = "Read the next chapter from the book",
                        mandatory = false, cursorValue = st.cursor,
                    )
                }
                val idx = st.cursor % chs.size
                val ch = chs[idx]
                val pages = if (ch.pageStart != null && ch.pageEnd != null && ch.pageEnd >= ch.pageStart) ch.pageStart..ch.pageEnd else null
                val subtitle = buildString {
                    append("Chapter ${Bn.bnNum(idx + 1)}/${Bn.bnNum(chs.size)}")
                    if (pages != null) append(" · pp. ${Bn.bnNum(pages.first)}–${Bn.bnNum(pages.last)}")
                    if (st.cursor >= chs.size) append(" · review")
                }
                return PlannedTask(
                    type = TaskType.CHAPTER, trackKey = key, ref = ch.id, items = emptyList(),
                    title = "$name: ${ch.title}", subtitle = subtitle,
                    mandatory = false, cursorValue = st.cursor,
                    subtasks = pages?.let { splitPages(it, k.splitPagesOver, k.chunkPages) }.orEmpty(),
                )
            }

            // E. বাংলাদেশ বিষয়াবলি — every day
            val bd = cfg.bangladeshSubject
            if (bd.isNotBlank() && !open(Tracks.subject(bd))) out += chapterTask(bd)

            // F. Remaining subjects — N per day in rotation (0 = all). Open (বকেয়া) ones count toward N.
            val rot = cfg.flexibleSubjects
            if (rot.isNotEmpty()) {
                val limit = if (k.subjectsPerDay <= 0) rot.size else minOf(k.subjectsPerDay, rot.size)
                var slots = limit - rot.count { open(Tracks.subject(it)) }
                val rs = state(Tracks.FLEX_ROTATION)
                val start = rs.cursor.mod(rot.size)
                var lastPicked = -1
                for (i in rot.indices) {
                    if (slots <= 0) break
                    val pos = (start + i) % rot.size
                    val sid = rot[pos]
                    if (open(Tracks.subject(sid))) continue
                    out += chapterTask(sid)
                    slots--
                    lastPicked = pos
                }
                if (lastPicked >= 0) {
                    updates[Tracks.FLEX_ROTATION] = rs.copy(cursor = (lastPicked + 1) % rot.size, lastAssignedDay = input.today)
                }
            }
        }
        } // end rotation mode

        // ---- Weekly exam (Friday night by default): what was read this week ----
        if (k.weeklyExam && LocalDate.ofEpochDay(input.today).dayOfWeek.value == k.weeklyExamDay && !open(Tracks.WEEKLY_EXAM)) {
            out += PlannedTask(
                type = TaskType.EXAM, trackKey = Tracks.WEEKLY_EXAM, ref = input.today.toString(), items = emptyList(),
                title = "Weekly exam",
                subtitle = "What you read this week — ${Bn.bnCount(k.weeklyExamQuestions)} questions, −0.5 per wrong",
                mandatory = true, cursorValue = null,
            )
        }

        // ---- Mistake bank: review what is due ----
        if (input.dueMistakes > 0 && k.mistakeReviewPerDay > 0 && !open(Tracks.REVIEW)) {
            val n = minOf(input.dueMistakes, k.mistakeReviewPerDay)
            out += PlannedTask(
                type = TaskType.REVIEW, trackKey = Tracks.REVIEW, ref = "", items = emptyList(),
                title = "Mistake review: ${Bn.bnCount(n)}",
                subtitle = "Optional · won't stack if skipped",
                mandatory = false, cursorValue = null,
            )
        }

        return PlanOutput(out, updates.values.toList())
    }

    private fun routineTask(plan: RoutinePlan, cursor: Int, slot: String, k: Knobs): PlannedTask {
        // The routine never ends: after the last day it starts again from Day 1 (রাউন্ড ২, ৩ …).
        val idx = cursor % plan.size
        val round = cursor / plan.size + 1
        val (w, d) = plan.days[idx]
        val where = "Week ${Bn.bnNum(w.week)} · Day ${Bn.bnNum(d.day)}" + if (round > 1) " · round ${Bn.bnNum(round)}" else ""
        fun pg(book: String, p: String) = if (p.isBlank()) "" else " · $book p. $p"
        val key = Tracks.routine(slot)
        val ref = "$slot:${d.absDay}"
        return when (slot) {
            RoutinePlan.SLOT_MAIN -> {
                val item = d.main!!
                PlannedTask(
                    TaskType.ROUTINE, key, ref, emptyList(), item.text, "$where — ${w.title}" + pg("Blueprint", item.pages),
                    mandatory = true, cursorValue = cursor,
                    subtasks = RoutinePlan.pageRange(item.pages)?.let { splitPages(it, k.splitPagesOver, k.chunkPages) }.orEmpty(),
                )
            }
            RoutinePlan.SLOT_MATH -> PlannedTask(
                TaskType.ROUTINE, key, ref, emptyList(), d.math!!.text, where + pg("Blueprint", d.math.pages), mandatory = true, cursorValue = cursor,
            )
            RoutinePlan.SLOT_BANGLA -> PlannedTask(
                TaskType.ROUTINE, key, ref, emptyList(), "Bangla: ${d.bangla!!.text}", where + pg("Blueprint", d.bangla.pages),
                mandatory = true, cursorValue = cursor,
            )
            RoutinePlan.SLOT_VOCAB -> {
                val v = d.vocab!!
                val title = if (v.words.isNotEmpty()) "English Vocab: ${v.words.joinToString(", ")}" else "English Vocab: ${v.text}"
                val sub = (if (v.words.isNotEmpty()) v.text else where) + pg("VocabVision", v.pages)
                PlannedTask(TaskType.ROUTINE, key, ref, v.words, title, sub, mandatory = true, cursorValue = cursor)
            }
            else -> PlannedTask(
                TaskType.ROUTINE, key, ref, emptyList(), "Extra: ${d.extra!!.text}", where + pg("Blueprint", d.extra.pages),
                mandatory = false, cursorValue = cursor,
            )
        }
    }

    /**
     * Next [n] ids starting at [cursor], wrapping to the start once the pool is exhausted.
     * Returns the chosen ids and the new cursor. Nothing repeats until every item has been used.
     */
    fun takeWrapping(ids: List<String>, cursor: Int, n: Int): Pair<List<String>, Int> {
        if (ids.isEmpty() || n <= 0) return emptyList<String>() to cursor
        val size = ids.size
        val start = if (cursor in 0 until size) cursor else 0
        val count = minOf(n, size)
        val chosen = (0 until count).map { ids[(start + it) % size] }
        return chosen to (start + count) % size
    }

    /** Splits a long page range into "পৃ. ১০১–১১০" sub-tasks. */
    fun splitPages(pages: IntRange, over: Int, chunk: Int): List<PlannedSub> {
        val count = pages.last - pages.first + 1
        if (count <= over) return emptyList()
        return (pages.first..pages.last step chunk).map { from ->
            val to = minOf(pages.last, from + chunk - 1)
            PlannedSub("pp. ${Bn.bnNum(from)}–${Bn.bnNum(to)}", "pages:$from-$to")
        }
    }

    /** Splits a task into N equal parts (used by "ভাগ করুন" when no page range is known). */
    fun splitParts(parts: Int): List<PlannedSub> =
        (1..parts).map { PlannedSub("Part ${Bn.bnNum(it)}/${Bn.bnNum(parts)}", "part:$it") }

    /**
     * Cursor rule for GRAMMAR / LITERATURE / CHAPTER tasks: ticking moves the track past this task;
     * unticking moves it back only if nothing has moved it further since.
     */
    fun cursorAfterStatusChange(current: TrackState, cursorValue: Int, done: Boolean): TrackState? = when {
        done && current.cursor < cursorValue + 1 -> current.copy(cursor = cursorValue + 1)
        !done && current.cursor == cursorValue + 1 -> current.copy(cursor = cursorValue)
        else -> null
    }
}