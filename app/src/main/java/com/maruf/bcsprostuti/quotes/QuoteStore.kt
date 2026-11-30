package com.maruf.bcsprostuti.quotes

import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.Instant

/** A quotation for the written exam: the quote, what it means, who said it, and where to use it. */
@Serializable
data class Quote(
    val id: String,
    val text: String,
    val meaning: String = "",
    val author: String = "",
    /** Written-exam topic / tag, e.g. "শিক্ষা", "দুর্নীতি", "মুক্তিযুদ্ধ". */
    val topic: String = "",
    val addedAt: String = "",
)

/** Bundled/shareable quote file: content/quotes/<name>.json */
@Serializable
data class QuotesFile(val schema: String = "bcs-quotes/1", val quotes: List<Quote> = emptyList())

/**
 * Quotes live in kv["quotes"] as a JSON list (user data: backed up, never overwritten by content imports;
 * bundled quote files only add quotes whose id isn't there yet).
 */
class QuoteStore(private val kv: KvDao) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val ser = ListSerializer(Quote.serializer())

    private fun decode(text: String?): List<Quote> =
        text?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyList()

    fun observe(): Flow<List<Quote>> = kv.observe(KEY).map { e -> decode(e?.value).sortedByDescending { it.addedAt } }

    suspend fun all(): List<Quote> = decode(kv.get(KEY)?.value)

    private suspend fun save(list: List<Quote>) = kv.put(KvEntry(KEY, json.encodeToString(ser, list)))

    suspend fun upsert(q: Quote) {
        val list = all().filter { it.id != q.id }
        save(list + q.copy(addedAt = q.addedAt.ifBlank { Instant.now().toString() }))
    }

    suspend fun delete(id: String) = save(all().filter { it.id != id })

    /** Adds bundled quotes that aren't in the store yet; returns how many were added. */
    suspend fun merge(incoming: List<Quote>): Int {
        val have = all()
        val ids = have.map { it.id }.toSet()
        val add = incoming.filter { it.id !in ids && it.text.isNotBlank() }
        if (add.isNotEmpty()) save(have + add)
        return add.size
    }

    suspend fun random(): Quote? = all().randomOrNull()

    fun exportText(list: List<Quote>): String = json.encodeToString(QuotesFile.serializer(), QuotesFile(quotes = list))

    companion object {
        const val KEY = "quotes"
        fun newId() = "q-" + System.currentTimeMillis().toString(36)
    }
}
