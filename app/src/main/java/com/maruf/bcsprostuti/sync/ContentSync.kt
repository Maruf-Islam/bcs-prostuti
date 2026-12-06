package com.maruf.bcsprostuti.sync

import android.content.Context
import com.maruf.bcsprostuti.content.ConfigRepository
import com.maruf.bcsprostuti.content.ContentImporter
import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import com.maruf.bcsprostuti.notes.NoteStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

/** Small GET helper (no library): follows redirects, 20 s timeouts, size cap. Download only — nothing is ever uploaded. */
object Http {
    fun get(url: String, accept: String? = null, maxBytes: Int = 64 * 1024 * 1024): ByteArray {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000; readTimeout = 30_000; instanceFollowRedirects = true
            setRequestProperty("User-Agent", "bcs-prostuti-app")
            accept?.let { setRequestProperty("Accept", it) }
        }
        try {
            if (c.responseCode !in 200..299) throw java.io.IOException("HTTP ${c.responseCode} for $url")
            c.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > maxBytes) throw java.io.IOException("download too large")
                }
                return out.toByteArray()
            }
        } finally { c.disconnect() }
    }
}

/**
 * Over-the-air shared content from the public updates repo (config.json → updateRepo): manifest.json lists every shared
 * file with its SHA-256; only new/changed shareable files are downloaded, verified and imported (JSON/CSV → importer
 * upserts, HTML → notes/shared). Private data (mistakes, entries, tasks, progress, settings, own notes, note state) is
 * never touched by an import and never sent anywhere.
 */
class ContentSync(
    private val context: Context,
    private val kv: KvDao,
    private val config: ConfigRepository,
    private val importer: ContentImporter,
    private val notes: NoteStore,
) {
    data class Result(val ok: Boolean, val files: Int, val summary: String)

    private val json = Json { ignoreUnknownKeys = true }
    private val ser = MapSerializer(String.serializer(), String.serializer())
    private val lock = Mutex()

    fun observeLastAt(): Flow<String?> = kv.observe(KEY_LAST).map { it?.value }

    private fun raw(repo: String, path: String) = "https://raw.githubusercontent.com/$repo/main/$path"

    suspend fun syncNow(): Result = lock.withLock {
        val repo = config.config.value.updateRepo.trim()
        if (repo.isEmpty()) return Result(false, 0, "No update repo set in config.json")
        withContext(Dispatchers.IO) {
            runCatching {
                val manifest = SyncPlan.parse(String(Http.get(raw(repo, "manifest.json")), Charsets.UTF_8))
                val known = kv.get(KEY_HASHES)?.value?.let { runCatching { json.decodeFromString(ser, it) }.getOrNull() }.orEmpty().toMutableMap()
                val todo = SyncPlan.changed(manifest, known)
                var report = ContentImporter.Report()
                var notesN = 0
                for (f in todo) {
                    val bytes = Http.get(raw(repo, f.path))
                    if (SyncPlan.sha256(bytes) != f.sha256.lowercase()) throw java.io.IOException("checksum mismatch: ${f.path}")
                    if (f.path.endsWith(".html")) {
                        notes.putShared(f.path, bytes, f.title, f.subject); notesN++
                    } else {
                        report += importer.importText(f.path, String(bytes, Charsets.UTF_8))
                    }
                    known[f.path] = f.sha256.lowercase()
                    kv.put(KvEntry(KEY_HASHES, json.encodeToString(ser, known))) // progress survives a dropped connection
                }
                kv.put(KvEntry(KEY_LAST, Instant.now().toString()))
                val parts = listOfNotNull(report.summary.takeIf { todo.size > notesN }, if (notesN > 0) "notes $notesN" else null)
                Result(true, todo.size, if (todo.isEmpty()) "Already up to date" else "Updated ${todo.size} files · " + parts.joinToString(", "))
            }.getOrElse { Result(false, 0, "Sync failed: ${it.message ?: it.javaClass.simpleName}") }
        }
    }

    companion object {
        const val KEY_HASHES = "sync.hashes"
        const val KEY_LAST = "sync.lastAt"
    }
}
