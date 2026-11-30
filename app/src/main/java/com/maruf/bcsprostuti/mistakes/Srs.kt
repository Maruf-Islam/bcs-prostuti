package com.maruf.bcsprostuti.mistakes

import com.maruf.bcsprostuti.data.MistakeItem
import java.security.MessageDigest
import java.text.Normalizer
import java.time.Duration
import java.time.Instant

/**
 * Same rules as the web mistake bank: review intervals [1,1,3,7,21] days by streak,
 * "আয়ত্তে" (mastered) at streak ≥ 3, statuses নতুন / রিভিশন চলছে / আয়ত্তে, options ক খ গ ঘ.
 */
object Srs {
    val INTERVALS = listOf(1, 1, 3, 7, 21)
    const val MASTERED_STREAK = 3
    val LETTERS = listOf("ক", "খ", "গ", "ঘ", "ঙ", "চ")

    const val STATUS_NEW = "নতুন"
    const val STATUS_LEARNING = "রিভিশন চলছে"
    const val STATUS_MASTERED = "আয়ত্তে"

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

    fun onAnswer(m: MistakeItem, correct: Boolean, now: Instant, myAnswer: String? = null): MistakeItem =
        if (correct) {
            m.copy(streak = m.streak + 1, reviews = m.reviews + 1, lastReviewed = now.toString())
        } else {
            m.copy(
                streak = 0, reviews = m.reviews + 1, wrongCount = m.wrongCount + 1, lastReviewed = now.toString(),
                myAnswer = myAnswer ?: m.myAnswer,
            )
        }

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
