package com.maruf.bcsprostuti.bank

import com.maruf.bcsprostuti.data.ContentDao
import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.Instant

/**
 * The user's fix for a doubtful (low-confidence) question: the right answer, and optionally a corrected question text
 * and options (when the book printed a wrong word, two right answers or none).
 */
@Serializable
data class Correction(val answer: String, val at: String = "", val question: String? = null, val options: List<String>? = null)

/**
 * "সংশোধন প্রয়োজন": the user picks the right answer for a doubtful question. Stored in kv["corrections"]
 * (questionId → answer; user data, backed up) and written into the question row (answer + confidence 'high'),
 * so the question joins quizzes. Content imports overwrite question rows, so [applyTo] re-applies them afterwards.
 */
class Corrections(private val kv: KvDao, private val content: ContentDao, private val onChange: () -> Unit = {}) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val ser = MapSerializer(String.serializer(), Correction.serializer())

    private fun decode(text: String?): Map<String, Correction> =
        text?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyMap()

    suspend fun all(): Map<String, Correction> = decode(kv.get(KEY)?.value)
    fun observe(): Flow<Map<String, Correction>> = kv.observe(KEY).map { decode(it?.value) }

    /** Only the answer (question/options unchanged, or keep an earlier text edit). */
    suspend fun set(questionId: String, answer: String) {
        val old = all()[questionId]
        save(questionId, Correction(answer, Instant.now().toString(), old?.question, old?.options))
    }

    /** Full edit: question text, options and answer (answer must be one of the options). */
    suspend fun edit(questionId: String, question: String, options: List<String>, answer: String) =
        save(questionId, Correction(answer, Instant.now().toString(), question, options))

    private suspend fun save(id: String, c: Correction) {
        kv.put(KvEntry(KEY, json.encodeToString(ser, all() + (id to c))))
        apply(id, c)
        onChange()
    }

    private suspend fun apply(id: String, c: Correction) {
        val q = content.questionsByIds(listOf(id)).firstOrNull() ?: return
        content.upsertQuestions(listOf(fixed(q, c)))
    }

    /** Duplicates merged away ([from] id → kept id): a fix on a removed copy moves to the kept question unless it has its own. */
    suspend fun moveAll(from: Map<String, String>) {
        val all = all()
        val moved = from.filter { (old, new) -> old in all && new !in all }
        if (moved.isEmpty()) return
        kv.put(KvEntry(KEY, json.encodeToString(ser, all + moved.map { (old, new) -> new to all.getValue(old) })))
    }

    /** After an import: put the user's fixes back into the (possibly overwritten) rows. */
    suspend fun applyTo(ids: Collection<String>) {
        val all = all()
        if (all.isEmpty()) return
        for (id in ids) all[id]?.let { apply(id, it) }
    }

    companion object Fix {
        fun fixed(q: com.maruf.bcsprostuti.data.Question, c: Correction): com.maruf.bcsprostuti.data.Question {
            val opts = c.options?.takeIf { it.size >= 2 } ?: q.options
            val ans = if (c.answer in opts || opts.isEmpty()) c.answer else q.answer
            return q.copy(question = c.question?.takeIf { it.isNotBlank() } ?: q.question, options = opts, answer = ans, confidence = "high")
        }
        const val KEY = "corrections"
    }

}
