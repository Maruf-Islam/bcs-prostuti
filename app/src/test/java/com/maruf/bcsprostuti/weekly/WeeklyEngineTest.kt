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
        streams = Reading.STREAM_NAMES.keys.associateWith { s -> (1..5).map { ChapterRef("toc-$s-0$it", "ch $it", it * 10, it * 10 + 5) } },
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
        assertEquals(20, byType.getValue(WType.IDIOM).single().items.size)
        val kinds = byType.getValue(WType.INPUT).map { it.ref }
        assertEquals(5, kinds.size) // prep + ows + 3 Bangla
        assertTrue(EntryKind.PREP in kinds && EntryKind.OWS in kinds)
        // group 0 (Bangla grammar + literature) + math + English grammar
        assertEquals(listOf("w:read:bn-grammar", "w:read:bn-lit", "w:read:math", "w:read:en-grammar"), byType.getValue(WType.READ).map { it.trackKey })
    }

    @Test
    fun stackingCursorsAndTopUpAreIdempotent() {
        val first = WeeklyEngine.plan(input(sat))
        val tracks = first.trackUpdates.associateBy { it.trackKey }
        // same day again (top-up): nothing new
        assertTrue(WeeklyEngine.plan(input(sat, tracks = tracks)).tasks.isEmpty())
        // next day: the next 5 words and the next reading group
        val sun = WeeklyEngine.plan(input(sat + 1, tracks = tracks))
        assertEquals(listOf("v6", "v7", "v8", "v9", "v10"), sun.tasks.first { it.type == WType.VOCAB }.items)
        assertTrue(sun.tasks.any { it.trackKey == "w:read:geography" })
        assertTrue(sun.tasks.any { it.trackKey == "w:read:mental" })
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
    fun banglaRotationCoversAllSevenEveryWeek() {
        for (week in 0L..13L) {
            val seen = (0..4).flatMap { EntryKind.banglaFor(it, week) }
            assertEquals(15, seen.size)
            assertEquals(EntryKind.BANGLA.toSet(), seen.toSet())
            (0..4).forEach { assertEquals(3, EntryKind.banglaFor(it, week).toSet().size) }
        }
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
        val st = TrackState("w:read:math", cursor = 2)
        assertEquals(3, WeeklyEngine.cursorAfterStatusChange(st, 2, true)!!.cursor)
        assertEquals(2, WeeklyEngine.cursorAfterStatusChange(st.copy(cursor = 3), 2, false)!!.cursor)
    }
}
