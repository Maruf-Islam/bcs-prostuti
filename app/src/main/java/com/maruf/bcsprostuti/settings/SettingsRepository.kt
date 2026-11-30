package com.maruf.bcsprostuti.settings

import com.maruf.bcsprostuti.content.ConfigRepository
import com.maruf.bcsprostuti.data.KvDao
import com.maruf.bcsprostuti.data.KvEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class SettingsRepository(
    private val kv: KvDao,
    private val configRepo: ConfigRepository,
    scope: CoroutineScope,
) {
    val knobs: StateFlow<Knobs> = combine(
        configRepo.config,
        kv.observe(KEY_OVERRIDES).map { parse(it?.value) },
    ) { cfg, overrides -> KnobsResolver.resolve(cfg.settings, overrides) }
        .stateIn(scope, SharingStarted.Eagerly, KnobsResolver.resolve(configRepo.config.value.settings, JsonObject(emptyMap())))

    /** Fresh read for workers/receivers that cannot wait for the flow. */
    suspend fun current(): Knobs =
        KnobsResolver.resolve(configRepo.config.value.settings, parse(kv.get(KEY_OVERRIDES)?.value))

    suspend fun update(transform: (Knobs) -> Knobs) {
        val defaults = KnobsResolver.resolve(configRepo.config.value.settings, JsonObject(emptyMap()))
        val updated = transform(current()).sanitized()
        kv.put(KvEntry(KEY_OVERRIDES, KnobsResolver.diff(defaults, updated).toString()))
    }

    suspend fun resetToDefaults() = kv.remove(KEY_OVERRIDES)

    private fun parse(text: String?): JsonObject =
        text?.let { runCatching { KnobsResolver.json.parseToJsonElement(it).jsonObject }.getOrNull() }
            ?: JsonObject(emptyMap())

    companion object {
        const val KEY_OVERRIDES = "settings.overrides"
    }
}
