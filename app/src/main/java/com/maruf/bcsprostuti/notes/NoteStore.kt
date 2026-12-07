package com.maruf.bcsprostuti.notes

import android.content.Context
import android.net.Uri
import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.time.Instant

/**
 * One HTML study note. [source] "user" (imported on this phone), "shared" (bundled / synced from the updates repo) or
 * "community" (added by another user, downloaded from the community library).
 */
@Serializable
data class NoteMeta(
    val id: String,
    val title: String,
    val subject: String = NoteHtml.GENERAL,
    val tags: List<String> = emptyList(),
    val fileName: String,
    val source: String = USER,
    val addedAt: String = "",
    val lastOpenedAt: String? = null,
    /** Shared notes can be hidden (not deleted — the next sync would bring them back). */
    val hidden: Boolean = false,
    /** Duplicate fingerprint of the HTML (CommunityKeys.noteKey); filled lazily for notes from before v1.22. */
    val key: String? = null,
    /** The community library's id for this note once it's there (uploaded by me, or already shared by someone). */
    val shareKey: String? = null,
    /** "Share with everyone" switched off for this note (user notes only). */
    val keepPrivate: Boolean = false,
) {
    companion object {
        const val USER = "user"
        const val SHARED = "shared"
        const val COMMUNITY = "community"
    }
}

/** Importing a file that is already in the library (same content, any source). */
class DuplicateNoteException(val existing: NoteMeta) : Exception("This note already exists: “${existing.title}”")

/** Pure helpers for note HTML. */
object NoteHtml {
    const val GENERAL = "General"

    /** `<title>` text (entities decoded, whitespace collapsed), else the first `<h1>`, else null. */
    fun title(html: String): String? {
        fun clean(s: String) = s.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ").trim().takeIf { it.isNotEmpty() }
        val t = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)?.groupValues?.get(1)?.let(::clean)
        return t ?: Regex("<h1[^>]*>(.*?)</h1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)?.groupValues?.get(1)?.let(::clean)
    }

    /** Stable id from the file's bytes (re-importing the same file finds the same note). */
    fun idFor(bytes: ByteArray, prefix: String = "n"): String =
        prefix + "-" + MessageDigest.getInstance("SHA-256").digest(bytes).take(6).joinToString("") { "%02x".format(it) }

    /** Shared notes: id from their path in the content/updates repo ("notes/bangla/samas.html" → "s-bangla-samas"). */
    fun sharedId(path: String): String =
        "s-" + path.removePrefix("content/").removePrefix("notes/").substringBeforeLast('.').lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

    /** The persistence bridge injected at the very top of `<head>` so it exists before the note's own scripts run. */
    // NotebookLM's API is async: notes `await getAppState()` and call `setAppState(s).catch(…)`, so every method
    // returns a Promise (a bare return made `.catch` throw and cut the note's button handler short).
    const val BRIDGE_JS = """<script>(function(){var B=window.BcsNoteBridge;if(!B)return;window.notebookAppApi={getAppState:function(){try{var s=B.getState();return Promise.resolve(s?JSON.parse(s):null)}catch(e){return Promise.resolve(null)}},setAppState:function(o){try{B.setState(JSON.stringify(o===undefined?null:o))}catch(e){}return Promise.resolve()},notifyAppReady:function(){try{B.ready()}catch(e){}return Promise.resolve()}};})();</script>"""

    fun withBridge(html: String): String {
        val head = Regex("<head[^>]*>", RegexOption.IGNORE_CASE).find(html)
        return when {
            head != null -> html.substring(0, head.range.last + 1) + BRIDGE_JS + html.substring(head.range.last + 1)
            else -> BRIDGE_JS + html
        }
    }
}

/**
 * HTML notes library, no Room migration: files in filesDir/notes/{user,shared}/<id>.html, metadata list in
 * kv["notes.index"], each note's saved interactive state in kv["note.state.<id>"] (backed up with kv).
 */
class NoteStore(private val context: Context, private val kv: KvDao) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val ser = ListSerializer(NoteMeta.serializer())

    private fun dir(source: String) = File(context.filesDir, "notes/$source").apply { mkdirs() }
    fun file(m: NoteMeta) = File(dir(m.source), m.fileName)

    private fun decode(text: String?) = text?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() } ?: emptyList()
    suspend fun all(): List<NoteMeta> = decode(kv.get(KEY_INDEX)?.value)
    fun observe(): Flow<List<NoteMeta>> = kv.observe(KEY_INDEX).map { decode(it?.value) }
    private suspend fun save(list: List<NoteMeta>) = kv.put(KvEntry(KEY_INDEX, json.encodeToString(ser, list)))
    suspend fun get(id: String) = all().firstOrNull { it.id == id }

    /** Copy an .html file picked on the phone into notes/user/. Returns the new (or existing) note. */
    suspend fun importUser(uri: Uri, title: String? = null, subject: String? = null): NoteMeta {
        val bytes = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
        val name = context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        return addUser(bytes, title ?: NoteHtml.title(String(bytes, Charsets.UTF_8)) ?: name?.substringBeforeLast('.') ?: "Untitled note", subject)
    }

    /** Throws [DuplicateNoteException] when the same content is already here (mine, shared or from the community). */
    suspend fun addUser(bytes: ByteArray, title: String, subject: String? = null): NoteMeta {
        val id = NoteHtml.idFor(bytes, "u")
        val key = com.maruf.bcsprostuti.community.CommunityKeys.noteKey(bytes)
        withKeys().firstOrNull { it.id == id || it.key == key || it.shareKey == key }?.let { throw DuplicateNoteException(it) }
        val m = NoteMeta(id, title, subject ?: NoteHtml.GENERAL, fileName = "$id.html", source = NoteMeta.USER, addedAt = Instant.now().toString(), key = key)
        File(dir(NoteMeta.USER), m.fileName).writeBytes(bytes)
        save(all() + m)
        return m
    }

    /** Bundled / synced note: (over)write the file; keeps the user's title/subject edits and hidden flag. */
    suspend fun putShared(path: String, bytes: ByteArray, title: String? = null, subject: String? = null): NoteMeta {
        val id = NoteHtml.sharedId(path)
        val old = all().firstOrNull { it.id == id }
        val m = old?.copy(fileName = "$id.html")
            ?: NoteMeta(id, title ?: NoteHtml.title(String(bytes, Charsets.UTF_8)) ?: path.substringAfterLast('/').substringBeforeLast('.'),
                subject ?: NoteHtml.GENERAL, fileName = "$id.html", source = NoteMeta.SHARED, addedAt = Instant.now().toString())
        File(dir(NoteMeta.SHARED), m.fileName).writeBytes(bytes)
        save(all().filter { it.id != id } + m)
        return m
    }

    /** A note another user shared (community library), stored under notes/community/. */
    suspend fun putCommunity(sha: String, title: String, subject: String, html: String): NoteMeta {
        val id = com.maruf.bcsprostuti.community.CommunityKeys.noteId(sha)
        val m = all().firstOrNull { it.id == id }
            ?: NoteMeta(id, title.ifBlank { "Untitled note" }, subject.ifBlank { NoteHtml.GENERAL }, fileName = "$id.html",
                source = NoteMeta.COMMUNITY, addedAt = Instant.now().toString(), key = sha, shareKey = sha)
        File(dir(NoteMeta.COMMUNITY), m.fileName).writeText(html)
        save(all().filter { it.id != id } + m)
        return m
    }

    /** Every note with its fingerprint (computed once for notes saved before fingerprints existed). */
    suspend fun withKeys(): List<NoteMeta> {
        val list = all()
        if (list.all { it.key != null }) return list
        val fixed = list.map { m -> if (m.key != null) m else m.copy(key = readHtml(m)?.let { com.maruf.bcsprostuti.community.CommunityKeys.noteKey(it) }) }
        save(fixed)
        return fixed
    }

    suspend fun setShared(id: String, shareKey: String) = save(all().map { if (it.id == id) it.copy(shareKey = shareKey) else it })

    suspend fun setKeepPrivate(id: String, keep: Boolean) = save(all().map { if (it.id == id) it.copy(keepPrivate = keep) else it })

    suspend fun update(id: String, title: String, subject: String) =
        save(all().map { if (it.id == id) it.copy(title = title.trim().ifEmpty { it.title }, subject = subject) else it })

    suspend fun setHidden(id: String, hidden: Boolean) = save(all().map { if (it.id == id) it.copy(hidden = hidden) else it })

    /** User notes only: file, metadata and saved state are removed. */
    suspend fun delete(id: String) {
        val m = get(id) ?: return
        if (m.source != NoteMeta.USER) return setHidden(id, true)
        file(m).delete()
        kv.remove(stateKey(id))
        save(all().filter { it.id != id })
    }

    suspend fun opened(id: String) = save(all().map { if (it.id == id) it.copy(lastOpenedAt = Instant.now().toString()) else it })

    fun readHtml(m: NoteMeta): String? = file(m).takeIf { it.exists() }?.readText()

    // ---- per-note interactive state (window.notebookAppApi) ----
    suspend fun state(id: String): String? = kv.get(stateKey(id))?.value
    suspend fun setState(id: String, value: String) = kv.put(KvEntry(stateKey(id), value))
    suspend fun clearState(id: String) = kv.remove(stateKey(id))

    companion object {
        const val KEY_INDEX = "notes.index"
        fun stateKey(id: String) = "note.state.$id"
    }
}
