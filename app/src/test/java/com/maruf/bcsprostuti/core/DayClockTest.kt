package com.maruf.bcsprostuti.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone

class DayClockTest {
    private val dhaka = ZoneId.of("Asia/Dhaka")

    @Test
    fun dayIsComputedInDhakaNotUtc() {
        // 18:30 UTC = 00:30 next day in Dhaka (UTC+6)
        val ms = Instant.parse("2026-11-30T18:30:00Z").toEpochMilli()
        assertEquals(LocalDate.of(2026, 12, 1).toEpochDay(), DayClock.epochDay(ms, dhaka))
        assertEquals(LocalDate.of(2026, 11, 30).toEpochDay(), DayClock.epochDay(ms, ZoneId.of("UTC")))
    }

    @Test
    fun deviceTimeZoneDoesNotMoveRollover() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
            val ms = Instant.parse("2026-11-30T18:30:00Z").toEpochMilli()
            val clock = DayClock(zone = { dhaka }, clockMillis = { ms })
            assertEquals(LocalDate.of(2026, 12, 1).toEpochDay(), clock.today())
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun nextTriggerTodayOrTomorrow() {
        val morning = ZonedDateTime.of(2026, 11, 30, 6, 0, 0, 0, dhaka).toInstant().toEpochMilli()
        val at7 = DayClock.nextTrigger(morning, LocalTime.of(7, 0), dhaka)
        assertEquals(ZonedDateTime.of(2026, 11, 30, 7, 0, 0, 0, dhaka).toInstant().toEpochMilli(), at7)
        // Exactly at the trigger time -> next day (alarm must not re-fire immediately)
        val again = DayClock.nextTrigger(at7, LocalTime.of(7, 0), dhaka)
        assertEquals(ZonedDateTime.of(2026, 12, 1, 7, 0, 0, 0, dhaka).toInstant().toEpochMilli(), again)
    }

    @Test
    fun nextTriggerSurvivesDstGap() {
        // America/New_York skips 02:00–03:00 on 2026-03-08.
        val ny = ZoneId.of("America/New_York")
        val now = ZonedDateTime.of(2026, 3, 8, 1, 0, 0, 0, ny).toInstant().toEpochMilli()
        val t = DayClock.nextTrigger(now, LocalTime.of(2, 30), ny)
        val z = Instant.ofEpochMilli(t).atZone(ny)
        assertTrue(t > now)
        assertEquals(LocalDate.of(2026, 3, 8), z.toLocalDate())
    }

    @Test
    fun nextTriggerAcrossDstFallBackHappensOncePerDay() {
        val ny = ZoneId.of("America/New_York")
        val now = ZonedDateTime.of(2026, 11, 1, 0, 30, 0, 0, ny).toInstant().toEpochMilli()
        val t1 = DayClock.nextTrigger(now, LocalTime.of(0, 0, 30), ny)
        assertEquals(LocalDate.of(2026, 11, 2), Instant.ofEpochMilli(t1).atZone(ny).toLocalDate())
    }

    @Test
    fun clockGoingBackwardsNeverReplansAnEarlierDay() {
        assertEquals(100L, DayClock.guardedDay(98, 100))
        assertEquals(101L, DayClock.guardedDay(101, 100))
        assertEquals(5L, DayClock.guardedDay(5, null))
    }

    @Test
    fun banglaDigitsAndTime() {
        Bn.latin = false
        assertEquals("১২৩", Bn.num(123))
        assertEquals("সকাল ৭:০৫", Bn.time(LocalTime.of(7, 5)))
        assertEquals("রাত ৯:০০", Bn.time(LocalTime.of(21, 0)))
        assertEquals("রাত ১২:০০", Bn.time(LocalTime.MIDNIGHT))
        Bn.latin = true
        assertEquals("123", Bn.num(123))
        assertEquals("সকাল 7:05", Bn.time(LocalTime.of(7, 5)))
        // stored text keeps Bangla digits; display converts
        assertEquals("অধ্যায় ১২", "অধ্যায় ${Bn.bnNum(12)}")
        assertEquals("50তম", Bn.show("৫০তম"))
    }
}
