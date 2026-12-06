package com.maruf.bcsprostuti.weekly

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * The weekly-stack routine's calendar (pure). A week runs Saturday → Friday:
 *  - Saturday–Wednesday: STUDY ("স্ট্যাকিং দিন" 1–5) — new memorizing items, stacked up to Wednesday, + reading slots
 *  - Thursday: REVISION ("রিভিশন দিন") — revise everything typed/learned this week, with matching MCQs
 *  - Friday: FRIDAY — clear the backlog; from Friday night the memorizing exam (must be done before Saturday's tasks)
 */
enum class Phase { STUDY, REVISION, FRIDAY }

object Week {
    const val ROUTINE_ID = "weekly-stack"

    private fun date(day: Long) = LocalDate.ofEpochDay(day)

    /** Saturday on or before [day]. */
    fun start(day: Long): Long {
        val d = date(day)
        val back = (d.dayOfWeek.value - DayOfWeek.SATURDAY.value + 7) % 7
        return day - back
    }

    fun phase(day: Long): Phase = when (date(day).dayOfWeek) {
        DayOfWeek.THURSDAY -> Phase.REVISION
        DayOfWeek.FRIDAY -> Phase.FRIDAY
        else -> Phase.STUDY
    }

    /** 0..4 for Saturday..Wednesday, -1 on Thursday/Friday. */
    fun studyIndex(day: Long): Int = if (phase(day) == Phase.STUDY) (day - start(day)).toInt() else -1

    /** Weeks since the epoch's first Saturday — used to vary the Bangla rotation week to week. */
    fun number(day: Long): Long = Math.floorDiv(start(day) - 2, 7)

    val DAY_NAMES = mapOf(
        DayOfWeek.SATURDAY to "শনিবার", DayOfWeek.SUNDAY to "রবিবার", DayOfWeek.MONDAY to "সোমবার", DayOfWeek.TUESDAY to "মঙ্গলবার",
        DayOfWeek.WEDNESDAY to "বুধবার", DayOfWeek.THURSDAY to "বৃহস্পতিবার", DayOfWeek.FRIDAY to "শুক্রবার",
    )

    fun dayName(day: Long): String = DAY_NAMES.getValue(date(day).dayOfWeek)

    /** Short phase label for the status bar. Digits are Bangla here; screens pass it through Bn.show(). */
    fun phaseLabel(day: Long): String = when (phase(day)) {
        Phase.STUDY -> "স্ট্যাকিং দিন ${"০১২৩৪৫"[studyIndex(day) + 1]}/৫"
        Phase.REVISION -> "রিভিশন দিন"
        Phase.FRIDAY -> "মুখস্থ পরীক্ষার দিন"
    }
}

/** What a typed memorizing entry is. Each has its daily target and the words used in the input sheet and the exam. */
data class EntryKindDef(
    val kind: String,
    val name: String,
    /** config subject id (bangla / english) */
    val subject: String,
    val perDay: Int,
    val termLabel: String,
    val answerLabel: String,
    /** MCQ stem; '%s' = the term. */
    val ask: String,
    /** question-bank topic names that hold matching MCQs */
    val bankTopics: List<String>,
    /** Third field (stored in EntryItem.note): label + placeholders shown in the input sheet. */
    val noteLabel: String = "নোট / উদাহরণ (ঐচ্ছিক)",
    val termHint: String = "",
    val answerHint: String = "",
    val noteHint: String = "",
    /** Short label put before the note when it is shown (stack, revision). */
    val notePrefix: String = "",
)

object EntryKind {
    const val PREP = "prep"
    const val OWS = "ows"
    const val BN_SYNONYM = "bn_synonym"
    const val BN_ANTONYM = "bn_antonym"
    const val BN_PARIBHASHIK = "bn_paribhashik"
    const val BN_BAGDHARA = "bn_bagdhara"
    const val BN_EKKOTHAY = "bn_ekkothay"
    const val BN_SHOBDOJOR = "bn_shobdojor"
    const val BN_SHUDDHI = "bn_shuddhi"

    val ALL = listOf(
        // term = the phrase with its preposition, answer = meaning, note = an example sentence
        EntryKindDef(PREP, "Appropriate Prepositions", "english", 10, "Appropriate Preposition", "অর্থ / Meaning", "'%s' এর অর্থ কী?",
            listOf("Appropriate Prepositions", "Preposition", "Group Verbs"),
            noteLabel = "উদাহরণ বাক্য / Example sentence (ঐচ্ছিক)", termHint = "যেমন: Abide by, Accused of",
            answerHint = "যেমন: মেনে চলা", noteHint = "যেমন: We must abide by the rules.", notePrefix = "উদাহরণ: "),
        EntryKindDef(OWS, "One-Word Substitution", "english", 10, "Description", "One word", "One word for: %s",
            listOf("Substitution")),
        EntryKindDef(BN_SYNONYM, "সমার্থক শব্দ", "bangla", 10, "শব্দ", "সমার্থক শব্দ", "'%s' শব্দের সমার্থক কোনটি?", listOf("সমার্থক শব্দ")),
        EntryKindDef(BN_ANTONYM, "বিপরীত শব্দ", "bangla", 20, "শব্দ", "বিপরীত শব্দ", "'%s' শব্দের বিপরীত শব্দ কোনটি?", listOf("বিপরীতার্থক শব্দ")),
        EntryKindDef(BN_PARIBHASHIK, "পারিভাষিক শব্দ", "bangla", 10, "ইংরেজি শব্দ", "পারিভাষিক / অর্থ", "'%s' এর পারিভাষিক শব্দ কোনটি?", listOf("পারিভাষিক শব্দ")),
        EntryKindDef(BN_BAGDHARA, "বাগধারা / প্রবাদ", "bangla", 10, "বাগধারা", "অর্থ", "'%s' বাগধারাটির অর্থ কী?", listOf("বাগধারা")),
        EntryKindDef(BN_EKKOTHAY, "এক কথায় প্রকাশ", "bangla", 10, "বাক্যাংশ", "এক কথায়", "এক কথায় প্রকাশ করুন: '%s'", listOf("এককথায় প্রকাশ")),
        EntryKindDef(BN_SHOBDOJOR, "শব্দজোড়", "bangla", 10, "শব্দ", "অর্থ / জোড়", "'%s' শব্দের সঠিক অর্থ/জোড় কোনটি?", listOf("সমার্থক শব্দ", "শব্দের অর্থ")),
        EntryKindDef(BN_SHUDDHI, "বাক্যশুদ্ধি ও বানান শুদ্ধি", "bangla", 10, "অশুদ্ধ", "শুদ্ধ", "শুদ্ধ রূপ কোনটি? (অশুদ্ধ: '%s')", listOf("বানান শুদ্ধি", "বাক্যশুদ্ধি")),
    )
    private val byKind = ALL.associateBy { it.kind }
    fun def(kind: String): EntryKindDef = byKind[kind] ?: EntryKindDef(kind, kind, "bangla", 10, "শব্দ", "উত্তর", "'%s'?", emptyList())

    /** The 7 Bangla বিরচন categories in rotation order. */
    val BANGLA = listOf(BN_SYNONYM, BN_ANTONYM, BN_PARIBHASHIK, BN_BAGDHARA, BN_EKKOTHAY, BN_SHOBDOJOR, BN_SHUDDHI)

    /**
     * 3 categories for study day [studyIndex] (0..4). 15 slots per week walk through the 7 categories twice (+1), so every
     * category is touched by Wednesday; the starting point moves every week so the extra slot rotates.
     */
    fun banglaFor(studyIndex: Int, weekNumber: Long): List<String> {
        if (studyIndex !in 0..4) return emptyList()
        val shift = Math.floorMod(weekNumber, 7L).toInt()
        return (0 until 3).map { BANGLA[(shift + studyIndex * 3 + it) % BANGLA.size] }
    }
}

/** Reading slots (Topic of each chapters.pdf streams). */
object Reading {
    data class Slot(val stream: String, val time: String)

    val STREAM_NAMES = mapOf(
        "bn-grammar" to "বাংলা ব্যাকরণ", "bn-lit" to "বাংলা সাহিত্য", "en-grammar" to "English Grammar", "en-lit" to "English Literature",
        "bangladesh" to "বাংলাদেশ বিষয়াবলি", "international" to "আন্তর্জাতিক বিষয়াবলি", "geography" to "ভূগোল ও দুর্যোগ",
        "science" to "সাধারণ বিজ্ঞান", "ict" to "আইসিটি", "math" to "গাণিতিক যুক্তি", "mental" to "মানসিক দক্ষতা", "ethics" to "নৈতিকতা ও সুশাসন",
    )
    val STREAM_SUBJECT = mapOf(
        "bn-grammar" to "bangla", "bn-lit" to "bangla", "en-grammar" to "english", "en-lit" to "english", "bangladesh" to "bangladesh",
        "international" to "international", "geography" to "geography", "science" to "science", "ict" to "ict", "math" to "math",
        "mental" to "mental", "ethics" to "ethics",
    )
    const val MORNING = "সকাল"
    const val NIGHT = "রাত"

    /** Rotating subject groups, one per study day in this fixed order (continues across weeks). */
    val GROUPS: List<List<Slot>> = listOf(
        listOf(Slot("bn-grammar", MORNING), Slot("bn-lit", NIGHT)),
        listOf(Slot("geography", MORNING), Slot("ethics", NIGHT), Slot("science", NIGHT)),
        listOf(Slot("bangladesh", MORNING), Slot("international", NIGHT)),
        listOf(Slot("ict", MORNING), Slot("en-lit", NIGHT)),
    )

    /** Every study day: one Math/Mental topic (alternating) in the morning and one English Grammar topic at night. */
    fun daily(mathMentalTurn: Int): List<Slot> =
        listOf(Slot(if (mathMentalTurn % 2 == 0) "math" else "mental", MORNING), Slot("en-grammar", NIGHT))
}
