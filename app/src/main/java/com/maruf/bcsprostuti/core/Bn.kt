package com.maruf.bcsprostuti.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Numbers and date/time text. Every number shown to the user goes through here.
 * [latin] (setting `latinDigits`, default on) shows 0-9 instead of ০-৯. Text stored in the DB (task titles made
 * by the planner) is always written with Bangla digits ([bnNum]); screens pass stored/content text through [show].
 */
object Bn {
    private const val DIGITS = "০১২৩৪৫৬৭৮৯"

    @Volatile
    var latin: Boolean = true

    fun bnDigits(s: String): String = buildString(s.length) {
        for (c in s) append(if (c in '0'..'9') DIGITS[c - '0'] else c)
    }

    fun latinDigits(s: String): String = buildString(s.length) {
        for (c in s) append(if (c in '০'..'৯') '0' + (c - '০') else c)
    }

    /** Display form of any text (content, stored titles, literals with digits). */
    fun show(s: String): String = if (latin) latinDigits(s) else s

    fun digits(s: String): String = if (latin) latinDigits(s) else bnDigits(s)

    fun num(n: Int): String = digits(n.toString())
    fun num(n: Long): String = digits(n.toString())
    /** Storage form: always Bangla digits (used by the planner for task titles). */
    fun bnNum(n: Int): String = bnDigits(n.toString())

    /** "৫টি" */
    fun count(n: Int): String = "${num(n)}টি"
    fun bnCount(n: Int): String = "${bnNum(n)}টি"

    val MONTHS = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর",
    )
    private val WEEKDAYS = listOf("সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার", "রবিবার")
    private val WEEKDAYS_SHORT = listOf("সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি", "রবি")

    fun weekday(d: DayOfWeek): String = WEEKDAYS[d.value - 1]
    fun weekdayShort(d: DayOfWeek): String = WEEKDAYS_SHORT[d.value - 1]
    fun date(d: LocalDate): String = "${num(d.dayOfMonth)} ${MONTHS[d.monthValue - 1]} ${num(d.year)}"
    fun dateShort(d: LocalDate): String = "${num(d.dayOfMonth)} ${MONTHS[d.monthValue - 1]}"
    fun dateWithDay(d: LocalDate): String = "${weekday(d.dayOfWeek)}, ${date(d)}"
    fun monthYear(d: LocalDate): String = "${MONTHS[d.monthValue - 1]} ${num(d.year)}"

    /** "সকাল ৭:০০" */
    fun time(t: LocalTime): String {
        val h = t.hour
        val part = when (h) {
            in 4..5 -> "ভোর"
            in 6..11 -> "সকাল"
            in 12..14 -> "দুপুর"
            in 15..17 -> "বিকেল"
            in 18..19 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "$part ${num(h12)}:${digits(t.minute.toString().padStart(2, '0'))}"
    }
}
