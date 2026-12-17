package com.maruf.bcsprostuti.mistakes

import com.maruf.bcsprostuti.data.MistakeItem
import java.security.MessageDigest
import java.text.Normalizer
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/**
 * Same rules as the web mistake bank: review intervals [1,1,3,7,21] days by streak,
 * "আয়ত্তে" (mastered) at streak ≥ 3, statuses নতুন / রিভিশন চলছে / আয়ত্তে, options ক খ গ ঘ.
 */
object Srs {
    val INTERVALS = listOf(1, 1, 3, 7, 21)
    const val MASTERED_STREAK = 3
    val LETTERS = listOf("A", "B", "C", "D", "E", "F")

    const val STATUS_NEW = "New"
    const val STATUS_LEARNING = "Learning"
    const val STATUS_MASTERED = "Mastered"

    fun status(m: MistakeItem): String = when {
        m.reviews == 0 && m.lastReviewed == null -> STATUS_NEW
        m.streak >= MASTERED_STREAK -> STATUS_MASTERED
        else -> STATUS_LEARNING
    }

    fun intervalDays(streak: Int): Int = INTERVALS[streak.coerceIn(0, INTERVALS.size - 1)]

    /** Never reviewed = due now. */
    fun dueAt(m: MistakeItem): Instant? {
        val last = parse(m.lastReviewed) ?: return null
        return last.plus(Duration.ofDays(intervalDays(m.streak).toLong()))
    }

    fun isDue(m: MistakeItem, now: Instant): Boolean = dueAt(m)?.let { !it.isAfter(now) } ?: true

    val DHAKA: ZoneId = ZoneId.of("Asia/Dhaka")

    fun reviewedOnDay(m: MistakeItem, day: Long, zone: ZoneId = DHAKA): Boolean =
        parse(m.lastReviewed)?.atZone(zone)?.toLocalDate()?.toEpochDay() == day

    /**
     * Optional review count left for [today]: capped at [perDay] (never stacks across days),
     * drops to 0 once [completedBatchToday] is true or [perDay] items were already reviewed today.
     */
    fun todayReviewRemaining(
        mistakes: List<MistakeItem>,
        perDay: Int,
        today: Long,
        now: Instant,
        zone: ZoneId = DHAKA,
        completedBatchToday: Boolean = false,
    ): Int {
        if (perDay <= 0 || completedBatchToday) return 0
        val due = mistakes.count { it.options.size >= 2 && isDue(it, now) }
        if (due == 0) return 0
        val reviewedToday = mistakes.count { reviewedOnDay(it, today, zone) }
        return minOf(due, (perDay - reviewedToday).coerceAtLeast(0))
    }

    /**
     * One answer to a mistake. Correct: the streak grows only if the last review was on an EARLIER calendar day in [zone]
     * (or never) — answering it three times in one sitting counts once; reviews/lastReviewed always update.
     * Wrong: streak back to 0, wrongCount+1.
     */
    fun onAnswer(m: MistakeItem, correct: Boolean, now: Instant, myAnswer: String? = null, zone: ZoneId = DHAKA): MistakeItem =
        if (correct) {
            val last = parse(m.lastReviewed)?.atZone(zone)?.toLocalDate()
            val newDay = last == null || last.isBefore(now.atZone(zone).toLocalDate())
            m.copy(streak = if (newDay) m.streak + 1 else m.streak, reviews = m.reviews + 1, lastReviewed = now.toString())
        } else {
            m.copy(
                streak = 0, reviews = m.reviews + 1, wrongCount = m.wrongCount + 1, lastReviewed = now.toString(),
                myAnswer = myAnswer ?: m.myAnswer,
            )
        }

    /** Right on 3 different days in a row (and a real MCQ): moves to the question bank (পরীক্ষা) — see Graduation. */
    fun shouldGraduate(m: MistakeItem): Boolean = m.streak >= MASTERED_STREAK && m.options.size >= 2 && m.answer in m.options

    /** "<where> · <date> (<original source>)" → "<original source>"; anything else unchanged. */
    fun originalSource(source: String): String =
        Regex("^[^()]* · [^()]*\\((.+)\\)$").find(source.trim())?.groupValues?.get(1)?.trim() ?: source.trim()

    /** The question-bank row a graduated mistake becomes. */
    fun toQuestion(m: MistakeItem): com.maruf.bcsprostuti.data.Question = com.maruf.bcsprostuti.data.Question(
        id = "grad-" + m.id.removePrefix("m-"), subject = m.subject, topic = m.topic.ifBlank { "অন্যান্য" }, question = m.question,
        options = m.options, answer = m.answer, explanation = m.explanation, source = originalSource(m.source).ifBlank { "Mastered from Mistakes" },
        answerSource = m.answerSource, confidence = "high",
    )

    /** Normalised question text used to find duplicates (NFC, lower-case, letters and digits only). */
    fun normKey(question: String): String =
        Normalizer.normalize(question.replace("<u>", "").replace("</u>", ""), Normalizer.Form.NFC).lowercase()
            .replace(Regex("[^\\p{L}\\p{M}\\p{N}]+"), "")

    fun idFor(normKey: String): String {
        val md = MessageDigest.getInstance("SHA-1").digest(normKey.toByteArray())
        return "m-" + md.take(6).joinToString("") { "%02x".format(it) }
    }

    /**
     * Merge an incoming copy into an existing one: keep the max wrongCount and the state of the most
     * recent review. Idempotent, so re-importing the same export never resets progress.
     */
    fun merge(existing: MistakeItem?, incoming: MistakeItem): MistakeItem {
        if (existing == null) return incoming
        val incomingNewer = (parse(incoming.lastReviewed) ?: Instant.EPOCH).isAfter(parse(existing.lastReviewed) ?: Instant.EPOCH)
        val base = if (incomingNewer) incoming.copy(id = existing.id) else existing
        return base.copy(
            wrongCount = maxOf(existing.wrongCount, incoming.wrongCount),
            explanation = base.explanation.ifBlank { existing.explanation.ifBlank { incoming.explanation } },
            answerSource = base.answerSource.ifBlank { existing.answerSource.ifBlank { incoming.answerSource } },
            addedAt = listOf(existing.addedAt, incoming.addedAt).filter { it.isNotBlank() }.minOrNull() ?: "",
            normKey = existing.normKey.ifBlank { incoming.normKey },
        )
    }

    fun parse(iso: String?): Instant? = iso?.takeIf { it.isNotBlank() }?.let { runCatching { Instant.parse(it) }.getOrNull() }
}
