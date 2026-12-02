package com.maruf.bcsprostuti.exam

import com.maruf.bcsprostuti.data.MistakeItem
import com.maruf.bcsprostuti.data.Question
import com.maruf.bcsprostuti.mistakes.Srs
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt
import kotlin.random.Random

/** One MCQ in a quiz, from the question bank ("q:<id>") or the mistake bank ("m:<id>"). */
data class QuizQuestion(
    val key: String,
    val subject: String,
    val topic: String,
    val question: String,
    val options: List<String>,
    val answer: String,
    val explanation: String = "",
    val source: String = "",
    val answerSource: String = "",
    val mistakeId: String? = null,
)

@Serializable
data class QuizAnswerLog(val key: String, val chosen: String? = null, val correct: Boolean = false)

data class Score(val total: Int, val correct: Int, val wrong: Int, val skipped: Int) {
    /** BCS preliminary marking: +1 correct, −0.5 wrong, 0 skipped. */
    val net: Double get() = correct - 0.5 * wrong
    val percent: Int get() = if (total == 0) 0 else ((net.coerceAtLeast(0.0) / total) * 100).roundToInt()
}

object QuizMode {
    const val WEEKLY = "weekly"
    const val REVIEW = "review"
    const val PRACTICE = "practice"
    const val CUSTOM = "custom"
    /** Weekly-stack routine: memorizing-only exam (one MCQ per item memorized this week). */
    const val MEMORIZE = "memorize"

    fun label(mode: String) = when (mode) {
        WEEKLY -> "সাপ্তাহিক পরীক্ষা"
        CUSTOM -> "নিজের পছন্দের পরীক্ষা"
        MEMORIZE -> "সাপ্তাহিক মুখস্থ পরীক্ষা"
        REVIEW -> "ভুল প্রশ্ন রিভিশন"
        else -> "অনুশীলন"
    }

    /** Exam-style (answers hidden until submit) vs. practice-style (feedback after each answer). */
    fun examStyle(mode: String) = mode == WEEKLY || mode == CUSTOM || mode == MEMORIZE
}

/** What the user picked in "নিজের পছন্দের পরীক্ষা": exam source, size, and subject -> topics (empty = all topics). */
data class CustomExamSpec(val exam: String, val count: Int, val subjects: Map<String, Set<String>>)

object QuizBuilder {
    /**
     * Split [n] questions across subjects in proportion to their marks (BCS weighting), largest remainder first.
     * A subject with fewer questions than its share gets what it has; the rest is shared among the others.
     */
    fun allocate(n: Int, marks: Map<String, Int>, available: Map<String, Int>): Map<String, Int> {
        val out = marks.keys.associateWith { 0 }.toMutableMap()
        var remaining = n.coerceAtMost(available.values.sum())
        var open = marks.keys.filter { (available[it] ?: 0) > 0 }
        while (remaining > 0 && open.isNotEmpty()) {
            val total = open.sumOf { marks[it]?.coerceAtLeast(1) ?: 1 }.toDouble()
            val exact = open.associateWith { remaining * (marks[it]?.coerceAtLeast(1) ?: 1) / total }
            val share = exact.mapValues { it.value.toInt() }.toMutableMap()
            var left = remaining - share.values.sum()
            for (s in open.sortedByDescending { exact.getValue(it) - share.getValue(it) }) { if (left == 0) break; share[s] = share.getValue(s) + 1; left-- }
            var given = 0
            for (s in open) {
                val room = (available[s] ?: 0) - out.getValue(s)
                val g = minOf(share.getValue(s), room)
                out[s] = out.getValue(s) + g; given += g
            }
            remaining -= given
            open = open.filter { (available[it] ?: 0) > out.getValue(it) }
            if (given == 0) break
        }
        return out.filterValues { it > 0 }
    }

    fun fromQuestion(q: Question) = QuizQuestion(
        "q:${q.id}", q.subject, q.topic, q.question, q.options, q.answer, q.explanation, q.source, q.answerSource,
    )

    fun fromMistake(m: MistakeItem) = QuizQuestion(
        "m:${m.id}", m.subject, m.topic, m.question, m.options, m.answer, m.explanation, m.source, m.answerSource, mistakeId = m.id,
    )

    /**
     * Weekly exam: about 70% from the question bank for this week's subjects, 30% from the mistake bank
     * (this week's subjects first, most-missed first). Short on either side → filled from the other,
     * then from other subjects. No duplicates (normalised question text).
     */
    fun weekly(bank: List<Question>, mistakes: List<MistakeItem>, subjects: Set<String>, n: Int, rnd: Random): List<QuizQuestion> {
        val usableBank = bank.filter { it.options.size >= 2 }
        val usableMist = mistakes.filter { it.options.size >= 2 }
        val bankIn = usableBank.filter { it.subject in subjects }.shuffled(rnd)
        val bankOut = usableBank.filter { it.subject !in subjects }.shuffled(rnd)
        val mistIn = usableMist.filter { it.subject in subjects }.shuffled(rnd).sortedByDescending { it.wrongCount }
        val mistOut = usableMist.filter { it.subject !in subjects }.shuffled(rnd).sortedByDescending { it.wrongCount }

        val wantBank = if (mistIn.isEmpty()) n else (n * 0.7).roundToInt()
        val picked = LinkedHashMap<String, QuizQuestion>()
        fun add(q: QuizQuestion, limit: Int) {
            if (picked.size < limit) picked.putIfAbsent(Srs.normKey(q.question), q)
        }
        bankIn.forEach { add(fromQuestion(it), wantBank) }
        mistIn.forEach { add(fromMistake(it), n) }
        bankIn.forEach { add(fromQuestion(it), n) }
        mistOut.forEach { add(fromMistake(it), n) }
        bankOut.forEach { add(fromQuestion(it), n) }
        return picked.values.toList().shuffled(rnd).map { shuffleOptions(it, rnd) }
    }

    /** Daily review: due items, most-missed first. */
    fun review(due: List<MistakeItem>, n: Int, rnd: Random): List<QuizQuestion> =
        due.filter { it.options.size >= 2 }
            .sortedWith(compareByDescending<MistakeItem> { it.wrongCount }.thenBy { it.lastReviewed ?: "" })
            .take(n).shuffled(rnd).map { shuffleOptions(fromMistake(it), rnd) }

    fun practice(bank: List<Question>, n: Int, rnd: Random): List<QuizQuestion> =
        bank.filter { it.options.size >= 2 }.shuffled(rnd).take(n).map { shuffleOptions(fromQuestion(it), rnd) }

    fun shuffleOptions(q: QuizQuestion, rnd: Random): QuizQuestion = q.copy(options = q.options.shuffled(rnd))

    fun score(questions: List<QuizQuestion>, chosen: Map<String, String?>): Score {
        var correct = 0
        var wrong = 0
        var skipped = 0
        for (q in questions) {
            val c = chosen[q.key]
            when {
                c == null -> skipped++
                c == q.answer -> correct++
                else -> wrong++
            }
        }
        return Score(questions.size, correct, wrong, skipped)
    }
}
