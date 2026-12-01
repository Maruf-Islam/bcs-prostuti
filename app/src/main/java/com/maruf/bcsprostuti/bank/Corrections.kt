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

/** The user's verified answer for a doubtful (low-confidence) question. */
@Serializable
data class Correction(val answer: String, val at: String = "")

/**
 * "সংশোধন প্রয়োজন": the user picks the right answer for a doubtful question. Stored in kv["corrections"]
 * (questionId → answer; user data, backed up) and written into the question row (answer + confidence 'high'),
 * so the question joins quizzes. Content imports overwrite question rows, so [applyTo] re-applies them afterwards.
 */
class Corrections(private val kv: KvDao, private val content: ContentDao) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val ser = MapSerializer(String.serializer(), Correction.serializer())

    private fun decode(text: String?): Map<String, Correction> =
        text?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyMap()

    suspend fun all(): Map<String, Correction> = decode(kv.get(KEY)?.value)
    fun observe(): Flow<Map<String, Correction>> = kv.observe(KEY).map { decode(it?.value) }

    suspend fun set(questionId: String, answer: String) {
        kv.put(KvEntry(KEY, json.encodeToString(ser, all() + (questionId to Correction(answer, Instant.now().toString())))))
        content.correctAnswer(questionId, answer)
    }

    /** After an import: put the user's answers back into the (possibly overwritten) rows. */
    suspend fun applyTo(ids: Collection<String>) {
        val all = all()
        if (all.isEmpty()) return
        for (id in ids) all[id]?.let { content.correctAnswer(id, it.answer) }
    }

    companion object {
        const val KEY = "corrections"
    }
}
