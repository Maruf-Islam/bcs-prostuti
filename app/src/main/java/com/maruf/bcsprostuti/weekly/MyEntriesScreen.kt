package com.maruf.bcsprostuti.weekly

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.data.EntryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** "My entries": every typed entry of every week — search, filter by kind, edit/delete any time. */
class MyEntriesViewModel(private val c: AppContainer) : ViewModel() {
    val entries: StateFlow<List<EntryItem>?> = c.weekly.observeAllEntries().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val editing = MutableStateFlow<EditTarget?>(null)
    val message = MutableStateFlow<String?>(null)

    fun openEdit(ref: String) = viewModelScope.launch(Dispatchers.IO) { editing.value = c.weekly.editTarget(ref) }
    fun close() { editing.value = null }
    fun save(ref: String, v: Map<String, String>) = viewModelScope.launch(Dispatchers.IO) {
        if (c.weekly.saveEdit(ref, v)) editing.value = null else message.value = "The first two fields can't be empty."
    }
    fun delete(ref: String) = viewModelScope.launch(Dispatchers.IO) { c.weekly.deleteItem(ref); editing.value = null }
}

@Composable
fun MyEntriesScreen(vm: MyEntriesViewModel, onBack: () -> Unit) {
    val all by vm.entries.collectAsStateWithLifecycle()
    val editing by vm.editing.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf<String?>(null) }
    var editMode by rememberSaveable { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val list = all.orEmpty()
    val kinds = remember(list) { list.map { it.kind }.distinct().sortedBy { k -> EntryKind.ALL.indexOfFirst { it.kind == k } } }
    val shown = remember(list, query, kind) {
        val q = query.trim().lowercase()
        list.filter { e -> (kind == null || e.kind == kind) && (q.isEmpty() || listOf(e.term, e.answer, e.note).any { it.lowercase().contains(q) }) }
            .sortedWith(compareByDescending<EntryItem> { it.day }.thenByDescending { it.id })
    }
    val byWeek = remember(shown) { shown.groupBy { it.weekStart }.toList().sortedByDescending { it.first } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Column(Modifier.weight(1f)) {
                Text("My entries", style = MaterialTheme.typography.headlineSmall)
                Text("Everything you typed: ${Bn.num(list.size)} items · Edit (or long-press) to fix one", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            EditToggle(editMode) { editMode = !editMode }
        }
        OutlinedTextField(
            query, { query = it }, singleLine = true, label = { Text("Search (word, meaning, example)") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { FilterChip(selected = kind == null, onClick = { kind = null }, label = { Text("All") }) }
            items(kinds) { k ->
                val n = list.count { it.kind == k }
                FilterChip(selected = kind == k, onClick = { kind = if (kind == k) null else k }, label = { Text("${EntryKind.def(k).name} (${Bn.num(n)})") })
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            if (all == null) item { Text("Loading…", color = cs.onSurfaceVariant, modifier = Modifier.padding(20.dp)) }
            else if (shown.isEmpty()) item {
                Text(if (list.isEmpty()) "Nothing written yet — use \"Write\" on a daily task." else "No matches.",
                    color = cs.onSurfaceVariant, modifier = Modifier.padding(20.dp))
            }
            byWeek.forEach { (week, items) ->
                item(key = "w$week") {
                    Surface(color = cs.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Text("Week of ${Bn.date(LocalDate.ofEpochDay(week))} · ${Bn.num(items.size)}", style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
                    }
                }
                items(items, key = { it.id }) { e ->
                    Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 6.dp)) {
                        Text("${EntryKind.def(e.kind).name} · ${Week.dayName(e.day)}", style = MaterialTheme.typography.labelSmall, color = cs.outline)
                        MemoItemView(MemoEntry(e.kind, e.term, e.answer, e.note, e.day, "entry:${e.id}"), editing = editMode, onEdit = { vm.openEdit("entry:${e.id}") })
                    }
                }
            }
        }
    }
    editing?.let { t -> EditItemDialog(t, onSave = { vm.save(t.ref, it) }, onDelete = { vm.delete(t.ref) }, onDismiss = vm::close) }
}
