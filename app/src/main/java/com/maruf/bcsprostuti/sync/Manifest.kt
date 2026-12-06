package com.maruf.bcsprostuti.sync

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.MessageDigest

/** `manifest.json` at the root of the public updates repo (written by scripts/publish_public.sh). */
@Serializable
data class Manifest(val schema: String = "bcs-manifest/1", val updatedAt: String = "", val files: List<ManifestFile> = emptyList())

@Serializable
data class ManifestFile(val path: String, val sha256: String, val size: Long = 0, val title: String? = null, val subject: String? = null)

/** Pure rules for over-the-air content sync. */
object SyncPlan {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val EXTENSIONS = setOf("json", "csv", "html")

    fun parse(text: String): Manifest = json.decodeFromString(Manifest.serializer(), text)

    /**
     * Only shared content may come in: json/csv/html under content's own folders, never personal data (mistakes/), work
     * files (_work/ or any "_" folder), backups, or anything trying to climb out of the folder.
     */
    fun isShareable(path: String): Boolean {
        val p = path.trim()
        if (p.isEmpty() || p.startsWith("/") || p.contains("..") || p.contains('\\')) return false
        if (p.substringAfterLast('.', "").lowercase() !in EXTENSIONS) return false
        val parts = p.split('/')
        if (parts.any { it.startsWith("_") || it.startsWith(".") }) return false
        if (parts.first() in setOf("mistakes", "backups")) return false
        return p == "config.json" || parts.size >= 2
    }

    /** Files to download: shareable, and new or changed compared to the hashes stored after the last sync. */
    fun changed(manifest: Manifest, known: Map<String, String>): List<ManifestFile> =
        manifest.files.filter { isShareable(it.path) && known[it.path] != it.sha256.lowercase() }
            // config first (subjects / exam bodies), then data, notes last
            .sortedWith(compareBy({ it.path != "config.json" }, { it.path.endsWith(".html") }, { it.path }))

    fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /** "v1.20" / "1.20" newer than "1.19"? Numeric per part; non-numeric tags are never newer. */
    fun isNewer(tag: String, current: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").removePrefix("V").split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() }
        val a = parts(tag)
        val b = parts(current)
        if (a.any { it == null } || a.isEmpty()) return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrNull(i) ?: 0
            val y = b.getOrNull(i) ?: 0
            if (x != y) return x > y
        }
        return false
    }
}
