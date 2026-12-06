package com.maruf.bcsprostuti.weekly

import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.data.TrackState
import com.maruf.bcsprostuti.plan.ChapterRef
import com.maruf.bcsprostuti.plan.PlanOutput
import com.maruf.bcsprostuti.plan.PlannedTask

/** Task types of the weekly-stack routine (stored in task.type). */
object WType {
    const val VOCAB = "W_VOCAB"
    const val IDIOM = "W_IDIOM"
    /** Typed memorizing: task.ref = entry kind (prep / ows / bn_*). */
    const val INPUT = "W_INPUT"
    /** One TOC chapter of a reading stream: task.ref = chapter id, cursorValue = chapter index. */
    const val READ = "W_READ"
    const val REVISION = "W_REVISION"
    /** Weekly memorizing exam: task.ref = weekStart. */
    const val EXAM = "W_EXAM"

    val ALL = listOf(VOCAB, IDIOM, INPUT, READ, REVISION, EXAM)
    val CURSOR_ON_TICK = setOf(READ)
}

object WTracks {
    const val VOCAB = "w:vocab"
    const val IDIOM = "w:idiom"
    const val GROUP = "w:group"
    const val MATH_MENTAL = "w:mathmental"
    const val REVISION = "w:revision"
    const val EXAM = "w:exam"
    fun input(kind: String) = "w:in:$kind"
    fun read(stream: String) = "w:read:$stream"
}

data class WeeklyInput(
    val today: Long,
    /** trackKeys of parent tasks that are still OPEN (from any day). */
    val openTrackKeys: Set<String>,
    val tracks: Map<String, TrackState>,
    /** Word Smart ids in alphabetical order, and id → word. */
    val vocabIds: List<String>,
    val vocabWords: Map<String, String>,
    val idiomIds: List<String>,
    val idiomTexts: Map<String, String>,
    /** stream → chapters in book order (content/toc). */
    val streams: Map<String, List<ChapterRef>>,
    val vocabPerDay: Int = 5,
    val idiomsPerDay: Int = 20,
)

/**
 * Builds the weekly-stack routine's NEW tasks for one day (pure: no Android, DB or clock). Same core rule as PlanEngine:
 * one open task per track — an unfinished task stays in the অসমাপ্ত queue and blocks that track. A track gets a task at most
 * once per day (TrackState.lastAssignedDay), so running this again after the queue is cleared only "tops up" what is missing.
 */
object WeeklyEngine {

    fun plan(input: WeeklyInput): PlanOutput {
        val updates = LinkedHashMap<String, TrackState>()
        fun state(key: String) = updates[key] ?: input.tracks[key] ?: TrackState(key)
        fun free(key: String) = key !in input.openTrackKeys && state(key).lastAssignedDay != input.today
        val out = mutableListOf<PlannedTask>()
        val today = input.today
        val weekStart = Week.start(today)

        when (Week.phase(today)) {
            Phase.STUDY -> {
                val si = Week.studyIndex(today)
                // ---- Memorizing: English vocabulary (5) and idioms (20), stacked up to Wednesday ----
                if (free(WTracks.VOCAB) && input.vocabIds.isNotEmpty()) {
                    val st = state(WTracks.VOCAB)
                    val start = st.cursor.coerceIn(0, input.vocabIds.size)
                    val ids = input.vocabIds.subList(start, minOf(input.vocabIds.size, start + input.vocabPerDay))
                    if (ids.isNotEmpty()) {
                        out += PlannedTask(
                            WType.VOCAB, WTracks.VOCAB, "", ids, "English Vocabulary: ${Bn.bnCount(ids.size)} new words",
                            ids.mapNotNull { input.vocabWords[it] }.joinToString(", "), mandatory = true, cursorValue = null,
                        )
                        updates[WTracks.VOCAB] = st.copy(cursor = start + ids.size, lastAssignedDay = today)
                    }
                }
                if (free(WTracks.IDIOM) && input.idiomIds.isNotEmpty()) {
                    val st = state(WTracks.IDIOM)
                    val start = st.cursor.coerceIn(0, input.idiomIds.size)
                    val ids = input.idiomIds.subList(start, minOf(input.idiomIds.size, start + input.idiomsPerDay))
                    if (ids.isNotEmpty()) {
                        out += PlannedTask(
                            WType.IDIOM, WTracks.IDIOM, "", ids, "Idioms & Phrases: ${Bn.bnCount(ids.size)}",
                            listOfNotNull(ids.firstOrNull()?.let { input.idiomTexts[it] }, ids.lastOrNull()?.let { input.idiomTexts[it] })
                                .distinct().joinToString(" … "),
                            mandatory = true, cursorValue = null,
                        )
                        updates[WTracks.IDIOM] = st.copy(cursor = start + ids.size, lastAssignedDay = today)
                    }
                }
                // ---- Typed memorizing: prepositions, one-word substitutions, 3 Bangla বিরচন categories ----
                val kinds = listOf(EntryKind.PREP, EntryKind.OWS) + EntryKind.banglaFor(si, Week.number(today))
                for (kind in kinds) {
                    val key = WTracks.input(kind)
                    if (!free(key)) continue
                    val d = EntryKind.def(kind)
                    val title = if (d.subject == "bangla") "Bangla: ${d.name} (${Bn.bnCount(d.perDay)})" else "${d.name}: ${Bn.bnCount(d.perDay)}"
                    out += PlannedTask(WType.INPUT, key, kind, emptyList(), title, "Read from the book and write them down", mandatory = true, cursorValue = null)
                    updates[key] = state(key).copy(lastAssignedDay = today, cursor = state(key).cursor + 1)
                }
                // ---- Reading slots: today's rotating group + daily Math/Mental and English Grammar ----
                val groupSt = state(WTracks.GROUP)
                val groupToday = groupSt.lastAssignedDay == today
                val groupIndex = if (groupToday) Math.floorMod(groupSt.cursor - 1, Reading.GROUPS.size) else Math.floorMod(groupSt.cursor, Reading.GROUPS.size)
                if (!groupToday) updates[WTracks.GROUP] = groupSt.copy(cursor = groupSt.cursor + 1, lastAssignedDay = today)
                val mmSt = state(WTracks.MATH_MENTAL)
                val mmToday = mmSt.lastAssignedDay == today
                val mmTurn = if (mmToday) mmSt.cursor - 1 else mmSt.cursor
                if (!mmToday) updates[WTracks.MATH_MENTAL] = mmSt.copy(cursor = mmSt.cursor + 1, lastAssignedDay = today)
                for (slot in Reading.GROUPS[groupIndex] + Reading.daily(mmTurn)) {
                    val key = WTracks.read(slot.stream)
                    if (!free(key)) continue
                    val chapters = input.streams[slot.stream].orEmpty()
                    if (chapters.isEmpty()) continue
                    val st = state(key)
                    val idx = Math.floorMod(st.cursor, chapters.size)
                    val ch = chapters[idx]
                    val pages = if (ch.pageStart != null) " · p. ${Bn.bnNum(ch.pageStart)}" + (ch.pageEnd?.takeIf { it != ch.pageStart }?.let { "–${Bn.bnNum(it)}" } ?: "") else ""
                    out += PlannedTask(
                        WType.READ, key, ch.id, emptyList(), "${slot.time}: ${Reading.STREAM_NAMES[slot.stream] ?: slot.stream}",
                        "Chapter ${Bn.bnNum(idx + 1)}/${Bn.bnNum(chapters.size)}: ${ch.title}$pages", mandatory = true, cursorValue = st.cursor,
                    )
                    updates[key] = st.copy(lastAssignedDay = today)
                }
            }
            Phase.REVISION -> if (free(WTracks.REVISION)) {
                out += PlannedTask(
                    WType.REVISION, WTracks.REVISION, weekStart.toString(), emptyList(), "Thursday Revision Hub",
                    "All of this week's items by subject and topic, with matching MCQs", mandatory = true, cursorValue = null,
                )
                updates[WTracks.REVISION] = state(WTracks.REVISION).copy(lastAssignedDay = today)
            }
            Phase.FRIDAY -> if (free(WTracks.EXAM)) {
                out += PlannedTask(
                    WType.EXAM, WTracks.EXAM, weekStart.toString(), emptyList(), "Weekly memorizing exam",
                    "From Friday night · memorized items only · −0.5 per wrong · finish before Saturday's tasks", mandatory = true, cursorValue = null,
                )
                updates[WTracks.EXAM] = state(WTracks.EXAM).copy(lastAssignedDay = today)
            }
        }
        return PlanOutput(out, updates.values.toList())
    }

    /** Reading cursor after ticking/unticking (same rule as PlanEngine: move past the chapter only on tick). */
    fun cursorAfterStatusChange(current: TrackState, cursorValue: Int, done: Boolean): TrackState? = when {
        done && current.cursor <= cursorValue -> current.copy(cursor = cursorValue + 1)
        !done && current.cursor == cursorValue + 1 -> current.copy(cursor = cursorValue)
        else -> null
    }
}
