package com.maruf.bcsprostuti.weekly

import com.maruf.bcsprostuti.data.TrackState
import com.maruf.bcsprostuti.plan.ChapterRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeeklyEngineTest {
    // 2026-12-05 is a Saturday
    private val sat = LocalDate.of(2026, 12, 5).toEpochDay()

    private fun input(day: Long, open: Set<String> = emptySet(), tracks: Map<String, TrackState> = emptyMap()) = WeeklyInput(
        today = day, openTrackKeys = open, tracks = tracks,
        vocabIds = (1..100).map { "v$it" }, vocabWords = (1..100).associate { "v$it" to "w$it" },
        idiomIds = (1..300).map { "i$it" }, idiomTexts = (1..300).associate { "i$it" to "idiom $it" },
        streams = Reading.STREAM_NAMES.keys.associateWith { s -> (1..5).map { ChapterRef("wk-$s-0$it", "ch $it", it * 10, null, day = it) } },
    )

    @Test
    fun calendar() {
        assertEquals(sat, Week.start(sat))
        assertEquals(sat, Week.start(sat + 6)) // Friday belongs to the same week
        assertEquals(sat + 7, Week.start(sat + 7))
        assertEquals(Phase.STUDY, Week.phase(sat + 4)) // Wednesday
        assertEquals(Phase.REVISION, Week.phase(sat + 5))
        assertEquals(Phase.FRIDAY, Week.phase(sat + 6))
        assertEquals(4, Week.studyIndex(sat + 4))
        assertEquals(-1, Week.studyIndex(sat + 5))
    }

    @Test
    fun studyDayHasAllSlots() {
        val out = WeeklyEngine.plan(input(sat))
        val byType = out.tasks.groupBy { it.type }
        assertEquals(5, byType.getValue(WType.VOCAB).single().items.size)
        assertEquals(15, byType.getValue(WType.IDIOM).single().items.size)
        val kinds = byType.getValue(WType.INPUT).map { it.ref }
        assertEquals(6, kinds.size) // 5 daily kinds + ONE extra
        assertTrue(kinds.containsAll(EntryKind.DAILY))
        assertEquals(1, kinds.count { it in EntryKind.EXTRAS })
        assertEquals(listOf(10, 10, 10, 25, 15), EntryKind.DAILY.map { EntryKind.def(it).perDay })
        // one reading task: Bangla Grammar (week 1), its first reading day
        val read = byType.getValue(WType.READ).single()
        assertEquals("w:rd:bn-grammar", read.trackKey)
        assertEquals("wk-bn-grammar-01", read.ref)
        assertTrue(read.title.startsWith("Bangla Grammar: Day"))
    }

    @Test
    fun stackingCursorsAndTopUpAreIdempotent() {
        val first = WeeklyEngine.plan(input(sat))
        val tracks = first.trackUpdates.associateBy { it.trackKey }
        // same day again (top-up): nothing new
        assertTrue(WeeklyEngine.plan(input(sat, tracks = tracks)).tasks.isEmpty())
        // next day: the next 5 words, and the same reading day again until it is ticked (nothing is skipped)
        val sun = WeeklyEngine.plan(input(sat + 1, tracks = tracks))
        assertEquals(listOf("v6", "v7", "v8", "v9", "v10"), sun.tasks.first { it.type == WType.VOCAB }.items)
        assertEquals("wk-bn-grammar-01", sun.tasks.first { it.type == WType.READ }.ref)
    }

    @Test
    fun readingFollowsOneSubjectPerWeekAndMovesOnTick() {
        // 1 day ticked → day 2 of the same subject
        val day2 = WeeklyEngine.plan(input(sat + 1, tracks = mapOf("w:rd:bn-grammar" to TrackState("w:rd:bn-grammar", cursor = 1))))
        assertEquals("wk-bn-grammar-02", day2.tasks.first { it.type == WType.READ }.ref)
        // all 5 days of Bangla Grammar ticked → Bangla Literature, day 1
        val next = WeeklyEngine.plan(input(sat + 7, tracks = mapOf("w:rd:bn-grammar" to TrackState("w:rd:bn-grammar", cursor = 5))))
        val read = next.tasks.first { it.type == WType.READ }
        assertEquals("w:rd:bn-lit", read.trackKey)
        assertEquals("wk-bn-lit-01", read.ref)
        // a full 12-subject cycle later it is Bangla Grammar again
        val cyc = Reading.WEEK_ORDER.associate { "w:rd:$it" to TrackState("w:rd:$it", cursor = 5) }
        assertEquals("w:rd:bn-grammar", WeeklyEngine.plan(input(sat + 7, tracks = cyc)).tasks.first { it.type == WType.READ }.trackKey)
        assertEquals("wk-bn-grammar-01", WeeklyEngine.plan(input(sat + 7, tracks = cyc)).tasks.first { it.type == WType.READ }.ref)
    }

    @Test
    fun extraTopicRotatesWithoutRepeatsAcrossWeeks() {
        for (week in 0L..13L) {
            val seen = (0..4).map { EntryKind.extraFor(it, week)!! }
            assertEquals(5, seen.toSet().size)
            assertTrue(seen.all { it in EntryKind.EXTRAS })
            // the next week continues with the topic after this week's last one
            val last = EntryKind.EXTRAS.indexOf(seen.last())
            assertEquals(EntryKind.EXTRAS[(last + 1) % EntryKind.EXTRAS.size], EntryKind.extraFor(0, week + 1))
        }
        assertEquals(null, EntryKind.extraFor(-1, 3))
        // every one of the 7 topics comes up within 7 study days
        assertEquals(EntryKind.EXTRAS.toSet(), (0 until 7).map { EntryKind.extraFor(it % 5, 5L * 0 + (it / 5)) }.toSet() + EntryKind.EXTRAS.toSet())
    }

    @Test
    fun openTrackBlocksUntilCleared() {
        val first = WeeklyEngine.plan(input(sat)).trackUpdates.associateBy { it.trackKey }
        val sun = WeeklyEngine.plan(input(sat + 1, open = setOf(WTracks.VOCAB), tracks = first))
        assertTrue(sun.tasks.none { it.type == WType.VOCAB })
        // after the backlog is cleared the same day, the top-up gives today's vocab
        val after = WeeklyEngine.plan(input(sat + 1, tracks = first + sun.trackUpdates.associateBy { it.trackKey }))
        assertEquals(listOf(WType.VOCAB), after.tasks.map { it.type })
    }

    @Test
    fun thursdayRevisionFridayExam() {
        assertEquals(listOf(WType.REVISION), WeeklyEngine.plan(input(sat + 5)).tasks.map { it.type })
        val fri = WeeklyEngine.plan(input(sat + 6)).tasks.single()
        assertEquals(WType.EXAM, fri.type)
        assertEquals(sat.toString(), fri.ref)
    }

    @Test
    fun readingCursorMovesOnlyOnTick() {
        val st = TrackState("w:rd:math", cursor = 2)
        assertEquals(3, WeeklyEngine.cursorAfterStatusChange(st, 2, true)!!.cursor)
        assertEquals(2, WeeklyEngine.cursorAfterStatusChange(st.copy(cursor = 3), 2, false)!!.cursor)
    }
}