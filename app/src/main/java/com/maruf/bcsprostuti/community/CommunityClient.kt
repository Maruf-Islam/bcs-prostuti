package com.maruf.bcsprostuti.community

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

@Serializable
data class RemoteNote(val sha: String = "", val title: String = "", val subject: String = "", val size: Int = 0, val created_at: String = "")

@Serializable
data class RemoteQuote(
    val norm: String = "", val text: String = "", val meaning: String = "", val author: String = "", val topic: String = "",
    val created_at: String = "",
)

@Serializable
private data class NewNote(val title: String, val subject: String, val html: String)

@Serializable
private data class NewQuote(val norm: String, val text: String, val meaning: String, val author: String, val topic: String)

@Serializable
private data class NoteHtmlRow(val html: String = "")

/**
 * The community library: a free Supabase project (config.json → community {url, key}) with two insert-only tables,
 * `notes` and `quotes` (scripts/community/supabase.sql). Talks to its REST API (PostgREST) with the public key only;
 * row-level security lets the app read and add, never change or delete. A duplicate insert answers 409 Conflict.
 */
class CommunityClient(private val url: String, private val key: String) {
    sealed interface Added {
        data class New(val sha: String) : Added
        /** The server already has it (409): same note/quote uploaded before by someone. */
        data object Exists : Added
        data class Failed(val message: String) : Added
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val base = url.trimEnd('/') + "/rest/v1"

    val configured: Boolean get() = url.isNotBlank() && key.isNotBlank()

    private data class Reply(val code: Int, val body: String)

    private fun call(method: String, path: String, body: String? = null, prefer: String? = null): Reply {
        val c = (URL(base + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20_000; readTimeout = 60_000
            setRequestProperty("apikey", key)
            // legacy anon keys are JWTs and go in Authorization too; new sb_publishable_ keys only as apikey
            if (key.startsWith("eyJ")) setRequestProperty("Authorization", "Bearer $key")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "bcs-prostuti-app")
            prefer?.let { setRequestProperty("Prefer", it) }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val text = stream?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
            return Reply(code, text)
        } finally { c.disconnect() }
    }

    private fun enc(v: String) = URLEncoder.encode(v, "UTF-8")

    private fun added(r: Reply, sha: () -> String): Added = when (r.code) {
        in 200..299 -> Added.New(sha())
        409 -> Added.Exists
        else -> Added.Failed("HTTP ${r.code} ${r.body.take(160)}")
    }

    fun addNote(title: String, subject: String, html: String): Added {
        val r = call("POST", "/notes?select=sha", json.encodeToString(NewNote.serializer(), NewNote(title, subject, html)), "return=representation")
        return added(r) {
            runCatching { json.decodeFromString(ListSerializer(RemoteNote.serializer()), r.body).first().sha }.getOrDefault(CommunityKeys.noteKey(html))
        }
    }

    fun addQuote(q: RemoteQuote): Added = added(
        call("POST", "/quotes", json.encodeToString(NewQuote.serializer(), NewQuote(q.norm, q.text, q.meaning, q.author, q.topic)), "return=minimal"),
    ) { q.norm }

    /** Metadata of every shared note (small rows; pages of 1000). */
    fun notes(): List<RemoteNote> = paged { from ->
        "/notes?select=sha,title,subject,size,created_at&order=created_at.asc,sha.asc&limit=$PAGE&offset=$from"
    }.flatMap { json.decodeFromString(ListSerializer(RemoteNote.serializer()), it) }

    fun noteHtml(sha: String): String? {
        val r = call("GET", "/notes?select=html&sha=eq.${enc(sha)}")
        if (r.code !in 200..299) throw java.io.IOException("HTTP ${r.code}")
        return json.decodeFromString(ListSerializer(NoteHtmlRow.serializer()), r.body).firstOrNull()?.html
    }

    fun quotes(): List<RemoteQuote> = paged { from ->
        "/quotes?select=norm,text,meaning,author,topic,created_at&order=created_at.asc,norm.asc&limit=$PAGE&offset=$from"
    }.flatMap { json.decodeFromString(ListSerializer(RemoteQuote.serializer()), it) }

    fun findQuote(norm: String): RemoteQuote? {
        val r = call("GET", "/quotes?select=norm,text,meaning,author,topic,created_at&norm=eq.${enc(norm)}")
        if (r.code !in 200..299) throw java.io.IOException("HTTP ${r.code}")
        return json.decodeFromString(ListSerializer(RemoteQuote.serializer()), r.body).firstOrNull()
    }

    private fun paged(path: (Int) -> String): List<String> {
        val pages = mutableListOf<String>()
        var from = 0
        while (true) {
            val r = call("GET", path(from))
            if (r.code !in 200..299) throw java.io.IOException("HTTP ${r.code} ${r.body.take(160)}")
            pages += r.body
            val n = runCatching { Json.parseToJsonElement(r.body).let { it as kotlinx.serialization.json.JsonArray }.size }.getOrDefault(0)
            if (n < PAGE) break
            from += PAGE
        }
        return pages
    }

    companion object {
        const val PAGE = 1000
    }
}
