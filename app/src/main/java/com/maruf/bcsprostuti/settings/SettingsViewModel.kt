package com.maruf.bcsprostuti.settings

import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.content.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val knobs: StateFlow<Knobs> = c.settings.knobs
    val config: StateFlow<AppConfig> = c.config.config
    val counts: StateFlow<Map<String, Int>> = c.db.content().observeCounts()
        .map { rows -> rows.associate { it.key to it.n } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** One-line feedback shown in a snackbar. */
    val message = MutableStateFlow<String?>(null)

    fun update(transform: (Knobs) -> Knobs) {
        viewModelScope.launch(Dispatchers.IO) {
            c.settings.update(transform)
            c.alarms.scheduleAll(c.settings.current(), c.clock.millis())
        }
    }

    fun resetDefaults() {
        viewModelScope.launch(Dispatchers.IO) {
            c.settings.resetToDefaults()
            c.alarms.scheduleAll(c.settings.current(), c.clock.millis())
            message.value = "Settings reset to defaults"
        }
    }

    fun resetProgress() {
        viewModelScope.launch(Dispatchers.IO) {
            c.settings.update { it.copy(routineStart = null) } // routine waits for "রুটিন শুরু করুন"
            c.plan.resetProgress()
            c.afterTaskChange()
            message.value = "Progress reset — start the routine from Today"
        }
    }

    fun importFile(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            message.value = runCatching {
                val name = displayName(uri) ?: "import.json"
                val text = c.app.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                val r = c.importer.importText(name, text)
                buildString {
                    append("Imported: ").append(r.summary)
                    if (r.problems.isNotEmpty()) append(" · ${r.problems.size} problems: ").append(r.problems.take(3).joinToString("; "))
                }
            }.getOrElse { "Import failed: ${it.message}" }
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            message.value = runCatching {
                val text = c.backup.export()
                c.app.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(text) }
                "Backup saved"
            }.getOrElse { "Backup failed: ${it.message}" }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            message.value = runCatching {
                val text = c.app.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                val b = c.backup.restore(text)
                c.routineTick()
                "Restored (${b.exportedAt.take(10)}, ${b.tasks.size} tasks)"
            }.getOrElse { "Restore failed: ${it.message}" }
        }
    }

    private fun displayName(uri: Uri): String? =
        c.app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
            if (cur.moveToFirst()) cur.getString(0) else null
        }
}
