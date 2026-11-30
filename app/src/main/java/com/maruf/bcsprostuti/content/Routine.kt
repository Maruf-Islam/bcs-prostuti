package com.maruf.bcsprostuti.content

import kotlinx.serialization.Serializable

/**
 * content/routine/<id>.json ("bcs-routine/1"): a fixed day-by-day study plan (e.g. Batch Precision v4,
 * 16 weeks × 7 days). Each day has up to five slots; each slot is its own track in the planner.
 */
@Serializable
data class RoutineDoc(
    val schema: String = "",
    val id: String,
    val name: String,
    val source: String = "",
    val books: Map<String, String> = emptyMap(),
    val weeks: List<RoutineWeek> = emptyList(),
) {
    companion object {
        fun parse(text: String): RoutineDoc = AppConfig.json.decodeFromString(serializer(), text)
    }
}

@Serializable
data class RoutineWeek(
    val week: Int,
    val title: String,
    /** Subject ids read this week (drives the Friday exam). */
    val subjects: List<String> = emptyList(),
    val days: List<RoutineDay> = emptyList(),
)

@Serializable
data class RoutineDay(
    val day: Int,
    val absDay: Int,
    val live: String? = null,
    val selfTest: Boolean = false,
    val main: RoutineItem? = null,
    val math: RoutineItem? = null,
    val bangla: RoutineItem? = null,
    val vocab: RoutineVocab? = null,
    val extra: RoutineItem? = null,
)

@Serializable
data class RoutineItem(val text: String, val pages: String = "")

@Serializable
data class RoutineVocab(val text: String, val words: List<String> = emptyList(), val pages: String = "")

/** Flattened, index-addressable view of a routine (index 0 = Week 1 Day 1). */
class RoutinePlan(val doc: RoutineDoc) {
    val days: List<Pair<RoutineWeek, RoutineDay>> = doc.weeks.flatMap { w -> w.days.map { w to it } }
    val size: Int get() = days.size

    fun slotText(index: Int, slot: String): String? {
        val d = days.getOrNull(index)?.second ?: return null
        return when (slot) {
            SLOT_MAIN -> d.main?.text
            SLOT_MATH -> d.math?.text
            SLOT_BANGLA -> d.bangla?.text
            SLOT_VOCAB -> d.vocab?.text
            SLOT_EXTRA -> d.extra?.text
            else -> null
        }
    }

    companion object {
        const val SLOT_MAIN = "main"
        const val SLOT_MATH = "math"
        const val SLOT_BANGLA = "bangla"
        const val SLOT_VOCAB = "vocab"
        const val SLOT_EXTRA = "extra"
        val SLOTS = listOf(SLOT_MAIN, SLOT_MATH, SLOT_BANGLA, SLOT_VOCAB, SLOT_EXTRA)

        /** "৪১৩–৪২১" -> 413..421 (single range only). */
        fun pageRange(pages: String): IntRange? {
            val m = Regex("^([০-৯0-9]+)[–-]([০-৯0-9]+)$").find(pages.trim()) ?: return null
            val a = toInt(m.groupValues[1]) ?: return null
            val b = toInt(m.groupValues[2]) ?: return null
            return if (b >= a) a..b else null
        }

        private fun toInt(s: String): Int? =
            s.map { c -> if (c in '০'..'৯') '0' + (c - '০') else c }.joinToString("").toIntOrNull()
    }
}
