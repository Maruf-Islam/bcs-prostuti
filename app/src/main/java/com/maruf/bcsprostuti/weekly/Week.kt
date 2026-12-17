package com.maruf.bcsprostuti.weekly

import com.maruf.bcsprostuti.core.Bn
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
        DayOfWeek.SATURDAY to "Saturday", DayOfWeek.SUNDAY to "Sunday", DayOfWeek.MONDAY to "Monday", DayOfWeek.TUESDAY to "Tuesday",
        DayOfWeek.WEDNESDAY to "Wednesday", DayOfWeek.THURSDAY to "Thursday", DayOfWeek.FRIDAY to "Friday",
    )

    fun dayName(day: Long): String = DAY_NAMES.getValue(date(day).dayOfWeek)

    /** Short phase label for the status bar. Digits are Bangla here; screens pass it through Bn.show(). */
    fun phaseLabel(day: Long): String = when (phase(day)) {
        Phase.STUDY -> "Stacking day ${studyIndex(day) + 1}/5"
        Phase.REVISION -> "Revision day"
        Phase.FRIDAY -> "Memorizing exam day"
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
    val noteLabel: String = "Note / example (optional)",
    val termHint: String = "",
    val answerHint: String = "",
    val noteHint: String = "",
    /** Short label put before the note when it is shown (stack, revision). */
    val notePrefix: String = "",
    /** Short label of the counter chip on আজ. */
    val chip: String = "",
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
    /** শব্দের উৎস: term = the origin (দেশ / ভাষা), answer = its words ("আরবি : কলম, কিতাব"). */
    const val BN_ORIGIN = "bn_origin"
    const val ANALOGY = "analogy"
    const val LITERARY = "literary_terms"

    val ALL = listOf(
        // term = the phrase with its preposition, answer = meaning, note = an example sentence
        EntryKindDef(PREP, "Appropriate Prepositions", "english", 10, "Appropriate Preposition", "Meaning", "'%s' এর অর্থ কী?",
            listOf("Appropriate Prepositions", "Preposition", "Group Verbs"),
            noteLabel = "Example sentence (optional)", termHint = "e.g. Abide by, Accused of",
            answerHint = "e.g. মেনে চলা", noteHint = "e.g. We must abide by the rules.", notePrefix = "Ex: ", chip = "Prep"),
        EntryKindDef(OWS, "One-Word Substitution", "english", 10, "Description", "One word", "One word for: %s",
            listOf("Substitution"), chip = "One-word"),
        EntryKindDef(BN_SYNONYM, "Synonyms · সমার্থক শব্দ", "bangla", 10, "Word", "Synonym", "'%s' শব্দের সমার্থক কোনটি?", listOf("সমার্থক শব্দ"), chip = "সমার্থক"),
        EntryKindDef(BN_ANTONYM, "Antonyms · বিপরীত শব্দ", "bangla", 25, "Word", "Antonym", "'%s' শব্দের বিপরীত শব্দ কোনটি?", listOf("বিপরীতার্থক শব্দ"), chip = "বিপরীত"),
        EntryKindDef(BN_PARIBHASHIK, "Technical terms · পারিভাষিক শব্দ", "bangla", 15, "English term", "Bangla term / meaning", "'%s' এর পারিভাষিক শব্দ কোনটি?", listOf("পারিভাষিক শব্দ"), chip = "পারিভাষিক"),
        EntryKindDef(BN_BAGDHARA, "Idioms & proverbs · বাগধারা", "bangla", 10, "Idiom", "Meaning", "'%s' বাগধারাটির অর্থ কী?", listOf("বাগধারা"), chip = "বাগধারা"),
        EntryKindDef(BN_EKKOTHAY, "One-word expression · এক কথায় প্রকাশ", "bangla", 15, "Phrase", "In one word", "এক কথায় প্রকাশ করুন: '%s'", listOf("এককথায় প্রকাশ"), chip = "এক কথায়"),
        EntryKindDef(BN_ORIGIN, "Word origins · শব্দের উৎস", "bangla", 1, "Origin (দেশ / ভাষা)", "Words (শব্দসমূহ)", "'%s' উৎসের শব্দ কোনটি?",
            listOf("শব্দের উৎস"), noteLabel = "Note (optional)", termHint = "e.g. আরবি", answerHint = "e.g. কলম, কিতাব, দুনিয়া", chip = "উৎস"),
        EntryKindDef(BN_SHOBDOJOR, "Word pairs · শব্দজোড়", "bangla", 10, "Word", "Meaning / pair", "'%s' শব্দের সঠিক অর্থ/জোড় কোনটি?", listOf("সমার্থক শব্দ", "শব্দের অর্থ"), chip = "শব্দজোড়"),
        EntryKindDef(BN_SHUDDHI, "Corrections · বাক্য ও বানান শুদ্ধি", "bangla", 10, "Incorrect", "Correct", "শুদ্ধ রূপ কোনটি? (অশুদ্ধ: '%s')", listOf("বানান শুদ্ধি", "বাক্যশুদ্ধি"), chip = "শুদ্ধি"),
        EntryKindDef(ANALOGY, "Analogy", "english", 10, "Pair", "Matching pair", "Which pair has the same relation as '%s'?",
            listOf("Analogy", "Analogies"), termHint = "e.g. Doctor : Patient", answerHint = "e.g. Teacher : Student", chip = "Analogy"),
        EntryKindDef(LITERARY, "Literary Terms", "english", 3, "Literary term", "Meaning", "What is meant by '%s'?",
            listOf("Literary Terms", "Literature"), noteLabel = "Example (optional)", notePrefix = "Ex: ", chip = "Lit. terms"),
    )
    private val byKind = ALL.associateBy { it.kind }
    fun def(kind: String): EntryKindDef = byKind[kind] ?: EntryKindDef(kind, kind, "bangla", 10, "Term", "Answer", "'%s'?", emptyList())

    /** Typed memorizing of EVERY study day. */
    val DAILY = listOf(PREP, OWS, BN_SYNONYM, BN_ANTONYM, BN_PARIBHASHIK)

    /** One of these is added on each study day, in this order (the rotation continues from week to week). */
    val EXTRAS = listOf(BN_BAGDHARA, BN_EKKOTHAY, BN_ORIGIN, ANALOGY, LITERARY, BN_SHOBDOJOR, BN_SHUDDHI)

    /** Every Bangla kind (counters). */
    val BANGLA = ALL.filter { it.subject == "bangla" }.map { it.kind }

    /** The extra topic of study day [studyIndex] (0..4); continues where the previous week stopped. */
    fun extraFor(studyIndex: Int, weekNumber: Long): String? {
        if (studyIndex !in 0..4) return null
        return EXTRAS[Math.floorMod(weekNumber * 5 + studyIndex, EXTRAS.size.toLong()).toInt()]
    }

    /** Task title; digits are Bangla here, screens pass it through Bn.show(). */
    fun taskTitle(kind: String, extra: Boolean): String {
        val d = def(kind)
        return (if (extra) "Extra · " else "") + "${d.name}: ${Bn.bnCount(d.perDay)}"
    }
}

/** Weekly reading: one subject per week (content/toc/<stream>.json, rows grouped by notes "day=N"), one task per study day. */
object Reading {
    val STREAM_NAMES = mapOf(
        "bn-grammar" to "Bangla Grammar", "bn-lit" to "Bangla Literature", "en-grammar" to "English Grammar", "en-lit" to "English Literature",
        "bangladesh" to "Bangladesh Affairs", "international" to "International Affairs", "geography" to "Geography & Disaster",
        "science" to "General Science", "ict" to "ICT", "math" to "Math", "mental" to "Mental Ability", "ethics" to "Ethics & Governance",
    )
    val STREAM_SUBJECT = mapOf(
        "bn-grammar" to "bangla", "bn-lit" to "bangla", "en-grammar" to "english", "en-lit" to "english", "bangladesh" to "bangladesh",
        "international" to "international", "geography" to "geography", "science" to "science", "ict" to "ict", "math" to "math",
        "mental" to "mental", "ethics" to "ethics",
    )

    /** Subject of each reading week in order; the cycle repeats after the last. */
    val WEEK_ORDER = listOf(
        "bn-grammar", "bn-lit", "en-grammar", "en-lit", "bangladesh", "international",
        "geography", "science", "ict", "math", "mental", "ethics",
    )

    /** Reading days per subject = the study days of a week (Saturday–Wednesday). */
    const val DAYS = 5
}