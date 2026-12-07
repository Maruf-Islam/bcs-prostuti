package com.maruf.bcsprostuti.core

import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Days the app was opened (kv "activity.opened" = sorted JSON list of epoch days in the knobs' zone). Read by the web
 * version's Progress heatmap (green = opened / studied); the phone and web both append, and a backup restore / import
 * merges the two lists instead of replacing one with the other.
 */
object Activity {
    const val KEY = "activity.opened"
    private val ser = ListSerializer(Long.serializer())

    fun parse(text: String?): List<Long> = text?.let { runCatching { Json.decodeFromString(ser, it) }.getOrNull() } ?: emptyList()
    fun encode(days: Collection<Long>): String = Json.encodeToString(ser, days.toSortedSet().toList())
    fun union(a: String?, b: String?): String = encode(parse(a) + parse(b))

    suspend fun recordOpen(kv: KvDao, today: Long) {
        val days = parse(kv.get(KEY)?.value)
        if (today !in days) kv.put(KvEntry(KEY, encode(days + today)))
    }
}
