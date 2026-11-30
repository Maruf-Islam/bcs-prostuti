package com.maruf.bcsprostuti.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsTest {
    private fun rec(day: Long, complete: Boolean, total: Int = 10) =
        DayRecord(day, total, if (complete) total else total / 2, 6, if (complete) 6 else 3)

    private fun map(vararg days: Pair<Long, Boolean>) = days.associate { (d, c) -> d to rec(d, c) }

    @Test
    fun consistencyIgnoresTodayUntilComplete() {
        val r = map(1L to true, 2L to true, 3L to false, 4L to true, 5L to true, 6L to false, 7L to false)
        assertEquals(4 to 6, Stats.consistency(r, today = 7, firstDay = 1))
        val r2 = r + (7L to rec(7, true))
        assertEquals(5 to 7, Stats.consistency(r2, today = 7, firstDay = 1))
    }

    @Test
    fun missingDaysCountAsMissed() {
        val r = map(1L to true, 3L to true)
        assertEquals(2 to 3, Stats.consistency(r, today = 4, firstDay = 1))
    }

    @Test
    fun oneMissedDayDoesNotBreakStreak() {
        val r = map(1L to true, 2L to true, 3L to false, 4L to true, 5L to true)
        assertEquals(4, Stats.streak(r, today = 6, firstDay = 1))
    }

    @Test
    fun twoMissedDaysInARowBreakStreak() {
        val r = map(1L to true, 2L to true, 3L to false, 4L to false, 5L to true)
        assertEquals(1, Stats.streak(r, today = 6, firstDay = 1))
        assertEquals(2, Stats.bestStreak(r, 1, 5))
    }

    @Test
    fun todayCountsOnceComplete() {
        val r = map(1L to true, 2L to true)
        assertEquals(2, Stats.streak(r, today = 3, firstDay = 1))
        assertEquals(3, Stats.streak(r + (3L to rec(3, true)), today = 3, firstDay = 1))
    }

    @Test
    fun completeMeansAllMandatory() {
        assertTrue(DayRecord(1, 14, 6, 6, 6).complete)
        assertFalse(DayRecord(1, 14, 13, 6, 5).complete)
        assertTrue(DayRecord(1, 3, 3, 0, 0).complete)
        assertFalse(DayRecord(1, 0, 0, 0, 0).complete)
    }

    @Test
    fun loadBalancingNeedsConsecutiveUnfinishedDays() {
        val r = map(1L to false, 2L to false, 3L to false)
        assertTrue(Stats.keepsLeavingWork(r, today = 4, days = 3))
        val r2 = map(1L to false, 2L to true, 3L to false)
        assertFalse(Stats.keepsLeavingWork(r2, today = 4, days = 3))
    }
}
