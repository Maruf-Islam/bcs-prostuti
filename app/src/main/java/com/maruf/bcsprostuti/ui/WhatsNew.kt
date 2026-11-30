package com.maruf.bcsprostuti.ui

import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.BuildConfig
import com.maruf.bcsprostuti.data.KvEntry

/** Shows the CHANGELOG.md section for the installed version once after each update. */
object WhatsNew {
    private const val KEY = "whatsnew.seenCode"

    /** Text to show now, or null. A fresh install records the version silently. */
    suspend fun pending(c: AppContainer): String? {
        val kv = c.db.kv()
        val seen = kv.get(KEY)?.value?.toIntOrNull()
        kv.put(KvEntry(KEY, BuildConfig.VERSION_CODE.toString()))
        if (seen == null || seen >= BuildConfig.VERSION_CODE) return null
        return current(c)
    }

    fun current(c: AppContainer): String? {
        val text = runCatching { c.app.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() } }.getOrNull() ?: return null
        return section(text, BuildConfig.VERSION_NAME)
    }

    /** Lines under "## v<version>" up to the next "## " heading. */
    fun section(changelog: String, version: String): String? {
        val lines = changelog.lines()
        val start = lines.indexOfFirst { it.startsWith("## v$version ") || it.trim() == "## v$version" }
        if (start < 0) return null
        val body = lines.drop(start + 1).takeWhile { !it.startsWith("## ") }.joinToString("\n").trim()
        return body.ifEmpty { null }
    }
}
