package com.maruf.bcsprostuti.content

import android.content.Context
import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Holds the active AppConfig: the bundled assets/content/config.json, or a newer imported one. */
class ConfigRepository(private val context: Context, private val kv: KvDao) {
    private val bundled: AppConfig = runCatching {
        context.assets.open("content/config.json").bufferedReader().use { AppConfig.parse(it.readText()) }
    }.getOrDefault(AppConfig())

    private val _config = MutableStateFlow(bundled).also { SubjectNames.set(bundled) }
    val config: StateFlow<AppConfig> = _config

    suspend fun init() {
        val imported = kv.get(KEY_IMPORTED)?.value?.let { runCatching { AppConfig.parse(it) }.getOrNull() }
        if (imported != null && imported.version > bundled.version) _config.value = imported
        SubjectNames.set(_config.value)
    }

    /** Called by the importer for a config file inside a content pack. */
    suspend fun importConfig(text: String): AppConfig {
        val parsed = AppConfig.parse(text)
        if (parsed.version >= _config.value.version) {
            kv.put(KvEntry(KEY_IMPORTED, text))
            _config.value = parsed
            SubjectNames.set(parsed)
        }
        return parsed
    }

    companion object {
        const val KEY_IMPORTED = "config.imported"
    }
}
