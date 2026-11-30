package com.maruf.bcsprostuti.core

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * All "what day is it" logic. Days are computed in the configured zone (Asia/Dhaka by default),
 * never in the device's zone, so changing the phone's time zone does not move the rollover.
 */
class DayClock(
    private val zone: () -> ZoneId,
    private val clockMillis: () -> Long = System::currentTimeMillis,
) {
    fun zoneId(): ZoneId = zone()
    fun millis(): Long = clockMillis()
    fun now(): ZonedDateTime = Instant.ofEpochMilli(millis()).atZone(zone())
    fun today(): Long = epochDay(millis(), zone())

    companion object {
        fun epochDay(millis: Long, zone: ZoneId): Long =
            Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toEpochDay()

        /** Next instant strictly after [nowMillis] at which the wall clock in [zone] shows [time]. */
        fun nextTrigger(nowMillis: Long, time: LocalTime, zone: ZoneId): Long {
            val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
            var candidate = now.toLocalDate().atTime(time).atZone(zone)
            if (!candidate.toInstant().isAfter(now.toInstant())) {
                candidate = now.toLocalDate().plusDays(1).atTime(time).atZone(zone)
            }
            return candidate.toInstant().toEpochMilli()
        }

        /**
         * Days only move forward. If the device clock jumps backwards (manual change, bad NTP),
         * we stay on the last planned day instead of planning an "earlier" day again.
         */
        fun guardedDay(computed: Long, lastPlanned: Long?): Long =
            if (lastPlanned != null && computed < lastPlanned) lastPlanned else computed
    }
}
