package com.maruf.bcsprostuti.mistakes

import com.maruf.bcsprostuti.data.AppDatabase
import com.maruf.bcsprostuti.data.KvEntry
import com.maruf.bcsprostuti.data.MistakeItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.Instant

/** One mistake that moved to the question bank. [questionId] = the bank row it lives in (its own "grad-…" row or a duplicate). */
@Serializable
data class Graduated(val normKey: String, val questionId: String, val mistakeId: String, val subject: String = "", val at: String = "")

/**
 * ভুল প্রশ্ন → পরীক্ষা: a mistake answered right on 3 different days in a row ([Srs.shouldGraduate]) is upserted into the
 * `question` table (unless the bank already has the same question — matched by [Srs.normKey]) and removed from `mistake`.
 * kv["mistakes.graduated"] keeps the list (count for the summary card; bundled mistake imports skip these keys; backed up).
 * A later wrong answer in প্রশ্নব্যাংক/পরীক্ষা adds it back to ভুল প্রশ্ন with streak 0 (ExamRepository.applyAnswer).
 */
class Graduation(private val db: AppDatabase, private val onQuestionsChanged: () -> Unit = {}) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val ser = ListSerializer(Graduated.serializer())

    private fun decode(text: String?): List<Graduated> = text?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyList()

    suspend fun all(): List<Graduated> = decode(db.kv().get(KEY)?.value)
    fun observeCount(): Flow<Int> = db.kv().observe(KEY).map { decode(it?.value).size }
    suspend fun keys(): Set<String> = all().mapTo(HashSet()) { it.normKey }

    /** Call inside the caller's transaction. Returns true if [m] graduated. */
    suspend fun graduateIfMastered(m: MistakeItem, now: Instant): Boolean {
        if (!Srs.shouldGraduate(m)) return false
        val key = m.normKey.ifBlank { Srs.normKey(m.question) }
        val existing = db.content().questionTexts(m.subject).firstOrNull { Srs.normKey(it.key) == key }
            ?: db.content().questionTexts("").firstOrNull { Srs.normKey(it.key) == key }
        val qid = existing?.id ?: Srs.toQuestion(m).also { db.content().upsertQuestions(listOf(it)) }.id
        db.mistakes().delete(m.id)
        val list = all().filter { it.normKey != key } + Graduated(key, qid, m.id, m.subject, now.toString())
        db.kv().put(KvEntry(KEY, json.encodeToString(ser, list)))
        if (existing == null) onQuestionsChanged()
        return true
    }

    /** Mistakes that were already mastered before this rule existed (or imported mastered): move them now. */
    suspend fun sweep(now: Instant): Int {
        var n = 0
        for (m in db.mistakes().withStreakAtLeast(Srs.MASTERED_STREAK)) if (graduateIfMastered(m, now)) n++
        return n
    }

    /**
     * After a content import: a graduated "grad-…" row whose question now arrived from content is dropped (so the bank
     * has it once) and the record points at the content row.
     */
    suspend fun dedupeAgainst(imported: List<com.maruf.bcsprostuti.data.Question>) {
        val list = all()
        if (list.isEmpty() || imported.isEmpty()) return
        val byKey = imported.associateBy { Srs.normKey(it.question) }
        var changed = false
        val out = list.map { g ->
            val q = byKey[g.normKey]
            if (q != null && g.questionId.startsWith("grad-") && q.id != g.questionId) {
                db.content().deleteQuestions(listOf(g.questionId)); changed = true; g.copy(questionId = q.id)
            } else g
        }
        if (changed) db.kv().put(KvEntry(KEY, json.encodeToString(ser, out)))
    }

    companion object {
        const val KEY = "mistakes.graduated"
    }
}
