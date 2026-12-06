package com.maruf.bcsprostuti.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Numbers and date/time text for the (English) UI. Every number shown to the user goes through here, always as 0-9.
 * [show] turns Bangla digits in stored/content text (older task titles, mistake labels) into 0-9; Bangla words stay.
 * The object keeps its old name so call sites didn't change; [bnNum]/[bnCount] now also write Latin digits
 * (planner titles are English since v1.20).
 */
object Bn {
    private const val DIGITS = "০১২৩৪৫৬৭৮৯"

    /** Kept for the old `latinDigits` setting; digits are always 0-9 now. */
    @Volatile
    var latin: Boolean = true

    fun bnDigits(s: String): String = buildString(s.length) {
        for (c in s) append(if (c in '0'..'9') DIGITS[c - '0'] else c)
    }

    fun latinDigits(s: String): String = buildString(s.length) {
        for (c in s) append(if (c in '০'..'৯') '0' + (c - '০') else c)
    }

    /** Display form of any text (content, stored titles, literals with digits). */
    fun show(s: String): String = latinDigits(s)

    fun digits(s: String): String = latinDigits(s)

    /** Planner titles stored before v1.20 were Bangla: shown in English (new titles are English already). */
    private val LEGACY = listOf(
        Regex("([0-9০-৯]+)টি নতুন শব্দ") to "$1 new words",
        Regex("বই থেকে পড়ে নিজে লিখে রাখুন") to "Read from the book and write them down",
        Regex("^বাংলা বিরচন: ") to "Bangla: ",
        Regex("অধ্যায় ([0-9০-৯]+)/([0-9০-৯]+)") to "Chapter $1/$2",
        Regex("বৃহস্পতিবার রিভিশন হাব") to "Thursday Revision Hub",
        Regex("এই সপ্তাহের সব মুখস্থ — বিষয় ও টপিক ধরে, সাথে মিলিয়ে MCQ") to "All of this week's items by subject and topic, with matching MCQs",
        Regex("সাপ্তাহিক মুখস্থ পরীক্ষা") to "Weekly memorizing exam",
        Regex("ভুল প্রশ্ন রিভিশন: ") to "Mistake review: ",
        Regex("আগের ভুলগুলো আবার — ঠিক হলে পরের রিভিশন পিছিয়ে যায়") to "Earlier mistakes again — a right answer pushes the next review back",
        Regex(" · পৃ\\. ") to " · p. ",
        Regex("([0-9০-৯]+)টি") to "$1",
    )

    /** Display form of a stored task title/subtitle. */
    fun task(s: String): String = latinDigits(LEGACY.fold(s) { acc, (re, to) -> re.replace(acc, to) })

    fun num(n: Int): String = n.toString()
    fun num(n: Long): String = n.toString()
    /** Number inside text the planner stores (task titles). */
    fun bnNum(n: Int): String = n.toString()

    /** "5" — the old "৫টি" counter; callers add their own noun. */
    fun count(n: Int): String = n.toString()
    fun bnCount(n: Int): String = n.toString()

    val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val WEEKDAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val WEEKDAYS_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun weekday(d: DayOfWeek): String = WEEKDAYS[d.value - 1]
    fun weekdayShort(d: DayOfWeek): String = WEEKDAYS_SHORT[d.value - 1]
    /** "Dec 6, 2026" */
    fun date(d: LocalDate): String = "${MONTHS[d.monthValue - 1]} ${d.dayOfMonth}, ${d.year}"
    /** "Dec 6" */
    fun dateShort(d: LocalDate): String = "${MONTHS[d.monthValue - 1]} ${d.dayOfMonth}"
    /** "Sunday · Dec 6, 2026" */
    fun dateWithDay(d: LocalDate): String = "${weekday(d.dayOfWeek)} · ${date(d)}"
    fun monthYear(d: LocalDate): String = "${java.time.Month.of(d.monthValue).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)} ${d.year}"

    /** "7:00 AM" */
    fun time(t: LocalTime): String {
        val h = t.hour
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "$h12:${t.minute.toString().padStart(2, '0')} ${if (h < 12) "AM" else "PM"}"
    }
}
