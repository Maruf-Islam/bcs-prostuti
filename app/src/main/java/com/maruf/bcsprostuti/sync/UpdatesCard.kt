package com.maruf.bcsprostuti.sync

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.BuildConfig
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.ui.components.PosterCard
import com.maruf.bcsprostuti.ui.components.Stamp
import kotlinx.coroutines.launch

/** Settings → "Updates & Sync": app update banner, content sync now, daily auto-sync switch. */
@Composable
fun UpdatesCard(c: AppContainer) {
    val scope = rememberCoroutineScope()
    val available by c.updater.observeAvailable().collectAsState(initial = null)
    val lastAt by c.sync.observeLastAt().collectAsState(initial = null)
    val communityAt by c.community.observeLastAt().collectAsState(initial = null)
    val k by c.settings.knobs.collectAsState()
    var busy by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    val cs = MaterialTheme.colorScheme
    val repo = c.config.config.value.updateRepo
    PosterCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("Updates & Sync", style = MaterialTheme.typography.titleLarge, color = cs.primary)
        available?.let { r ->
            PosterCard(Modifier.padding(vertical = 8.dp), container = com.maruf.bcsprostuti.ui.theme.BcsTheme.colors.highlight, shadow = cs.primary) {
                Text("Update available: ${r.tag_name}", style = MaterialTheme.typography.titleMedium)
                Text("You have ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                r.body?.takeIf { it.isNotBlank() }?.let { Text(it.take(600), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp)) }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = busy == null && c.updater.apkOf(r) != null, onClick = {
                        busy = "Downloading…"
                        scope.launch {
                            runCatching { c.updater.download(r) }
                                .onSuccess { c.updater.install(it); status = "Installer opened" }
                                .onFailure { status = "Download failed: ${it.message}" }
                            busy = null
                        }
                    }) { Text("Download & Update") }
                    OutlinedButton(onClick = { c.updater.openInBrowser(r) }) { Text("Release page") }
                }
            }
        }
        Text(
            "Shared questions, notes and routines come from $repo. Notes and quotes you add go to the community library " +
                "(if sharing is on). Your mistakes, entries, progress, note answers and settings stay on this phone.",
            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
        )
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Stamp("App ${BuildConfig.VERSION_NAME}")
            Stamp("Last sync " + (lastAt?.let { com.maruf.bcsprostuti.mistakes.Srs.parse(it)?.atZone(java.time.ZoneId.systemDefault())?.toLocalDate()?.let(Bn::dateShort) } ?: "never"))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = busy == null, onClick = {
                busy = "Syncing…"
                scope.launch {
                    val a = c.sync.syncNow().summary
                    val b = if (c.community.configured) c.community.syncNow().summary else null
                    status = listOfNotNull(a, b).joinToString("\n"); busy = null
                }
            }) { Text("Sync Content Now") }
            OutlinedButton(enabled = busy == null, onClick = {
                busy = "Checking…"
                scope.launch {
                    status = c.updater.check(notify = false).fold({ r -> if (r == null) "You're on the latest version" else "Update ${r.tag_name} available" }, { "Check failed: ${it.message}" })
                    busy = null
                }
            }) { Text("Check app update") }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Daily background sync", style = MaterialTheme.typography.bodyLarge)
                Text("Wi-Fi / unmetered only, silent when offline", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            Switch(checked = k.autoSync, onCheckedChange = { v -> scope.launch { c.settings.update { it.copy(autoSync = v) }; SyncWorker.schedule(c.app, v) } })
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Share notes, quotes & questions I add", style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (!c.community.configured) "Community library not set up yet (config.json → community)"
                    else "Everyone gets them; the same note or quote is never stored twice · last " +
                        (communityAt?.let { com.maruf.bcsprostuti.mistakes.Srs.parse(it)?.atZone(java.time.ZoneId.systemDefault())?.toLocalDate()?.let(Bn::dateShort) } ?: "never"),
                    style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
                )
            }
            Switch(checked = k.shareMine, enabled = c.community.configured, onCheckedChange = { v -> scope.launch { c.settings.update { it.copy(shareMine = v) } } })
        }
        (busy ?: status)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp)) }
    }
}
