package com.maruf.bcsprostuti.plan

import com.maruf.bcsprostuti.content.AppConfig
import com.maruf.bcsprostuti.content.TopicDef
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.data.TrackState
import com.maruf.bcsprostuti.settings.Knobs

object TaskType {
    const val VOCAB = "VOCAB"
    const val MEMO = "MEMO"
    const val GRAMMAR = "GRAMMAR"
    const val LITERATURE = "LITERATURE"
    const val CHAPTER = "CHAPTER"
    const val SUB = "SUB"

    /** Types whose track cursor advances only when the task is ticked. */
    val CURSOR_ON_TICK = setOf(GRAMMAR, LITERATURE, CHAPTER)
}

object Tracks {
    const val VOCAB = "vocab"
    const val GRAMMAR = "grammar"
    const val LIT_BN = "lit:bn"
    const val LIT_EN = "lit:en"
    const val FLEX_ROTATION = "flex-rotation"
    fun memo(topicId: String) = "memo:$topicId"
    fun subject(subjectId: String) = "subject:$subjectId"
}

data class ChapterRef(val id: String, val title: String, val pageStart: Int?, val pageEnd: Int?)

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
                    review.isEmpty() -> "শব্দভান্ডার: ${Bn.count(fresh.size)} নতুন শব্দ"
                    fresh.isEmpty() -> "শব্দভান্ডার রিভিশন: ${Bn.count(review.size)} শব্দ"
                    else -> "শব্দভান্ডার: ${Bn.count(fresh.size)} নতুন + ${Bn.count(review.size)} রিভিশন"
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
                    subtitle = if (chosen.isEmpty()) "কনটেন্ট এখনো যোগ হয়নি — বই থেকে ${Bn.count(n)} মুখস্থ করুন"
                    else "${Bn.count(n)} আইটেম মুখস্থ + পরীক্ষা",
                    mandatory = true, cursorValue = null,
                    subtasks = listOf(
                        PlannedSub("মুখস্থ করুন (${Bn.count(n)})", "learn"),
                        PlannedSub("পরীক্ষা: নিজেকে যাচাই", "exam"),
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
                subtitle = "নোট পড়া + আগের বিসিএস প্রশ্নের টেস্ট" + if (revision) " · রিভিশন" else "",
                mandatory = true, cursorValue = st.cursor,
                subtasks = listOf(PlannedSub("নোট পড়ুন", "read"), PlannedSub("আগের বিসিএস প্রশ্নের টেস্ট", "exam")),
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
                    title = (if (side == "bn") "বাংলা সাহিত্য: " else "English Literature: ") + period.name,
                    subtitle = "নোট পড়া + যুগের পরীক্ষা" + if (revision) " · রিভিশন" else "",
                    mandatory = true, cursorValue = st.cursor,
                    subtasks = listOf(PlannedSub("নোট পড়ুন", "read"), PlannedSub("যুগের পরীক্ষা", "exam")),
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
                        title = "$name: অধ্যায় ${Bn.num(st.cursor + 1)}",
                        subtitle = "বই থেকে পরের অধ্যায় পড়ুন",
                        mandatory = false, cursorValue = st.cursor,
                    )
                }
                val idx = st.cursor % chs.size
                val ch = chs[idx]
                val pages = if (ch.pageStart != null && ch.pageEnd != null && ch.pageEnd >= ch.pageStart) ch.pageStart..ch.pageEnd else null
                val subtitle = buildString {
                    append("অধ্যায় ${Bn.num(idx + 1)}/${Bn.num(chs.size)}")
                    if (pages != null) append(" · পৃ. ${Bn.num(pages.first)}–${Bn.num(pages.last)}")
                    if (st.cursor >= chs.size) append(" · রিভিশন")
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

        return PlanOutput(out, updates.values.toList())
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
            PlannedSub("পৃ. ${Bn.num(from)}–${Bn.num(to)}", "pages:$from-$to")
        }
    }

    /** Splits a task into N equal parts (used by "ভাগ করুন" when no page range is known). */
    fun splitParts(parts: Int): List<PlannedSub> =
        (1..parts).map { PlannedSub("অংশ ${Bn.num(it)}/${Bn.num(parts)}", "part:$it") }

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
