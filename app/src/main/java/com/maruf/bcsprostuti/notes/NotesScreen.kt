package com.maruf.bcsprostuti.notes

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.maruf.bcsprostuti.content.SubjectNames
import com.maruf.bcsprostuti.ui.components.EmptyState
import com.maruf.bcsprostuti.ui.components.PosterCard
import com.maruf.bcsprostuti.ui.components.Stamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotesViewModel(private val c: AppContainer) : ViewModel() {
    val notes = c.notes.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val message = MutableStateFlow<String?>(null)
    /** A just-imported note waiting for its title/subject to be confirmed. */
    val editing = MutableStateFlow<NoteMeta?>(null)
    val subjects: List<String> get() = listOf(NoteHtml.GENERAL) + c.config.config.value.subjects.map { it.name }

    val communityOn: Boolean get() = c.community.configured
    val shareMine: Boolean get() = c.settings.knobs.value.shareMine

    init {
        // notes other users added since last time (quiet unless something new arrived)
        if (c.community.configured) viewModelScope.launch(Dispatchers.IO) {
            val r = c.community.syncNow()
            if (r.ok && !r.summary.endsWith("up to date")) message.value = r.summary
        }
    }

    fun import(uri: android.net.Uri) = viewModelScope.launch(Dispatchers.IO) {
        runCatching { c.notes.importUser(uri) }
            .onSuccess { editing.value = it; message.value = null }
            .onFailure { message.value = if (it is DuplicateNoteException) it.message else "Import failed: ${it.message}" }
    }
    fun edit(m: NoteMeta) { editing.value = m }
    fun closeEdit() { editing.value = null }
    /** Save title/subject; a note of mine is then shared with everyone unless "Share with everyone" was switched off. */
    fun save(id: String, title: String, subject: String, share: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        c.notes.update(id, title, subject)
        val m = c.notes.get(id)
        editing.value = null
        if (m?.source == NoteMeta.USER && m.shareKey == null) {
            c.notes.setKeepPrivate(id, !share)
            if (share) c.community.shareNote(id).message.takeIf { it.isNotBlank() }?.let { message.value = it }
        }
    }
    fun delete(m: NoteMeta) = viewModelScope.launch(Dispatchers.IO) { c.notes.delete(m.id); editing.value = null }
    fun setHidden(m: NoteMeta, hidden: Boolean) = viewModelScope.launch(Dispatchers.IO) { c.notes.setHidden(m.id, hidden) }
}

/** Study Notes (HTML): search, subject filter, import, edit mode (rename / subject / delete or hide). */
@Composable
/** [onBack] null = shown inside the Notes tab ([NotesHub]): no back arrow, no big title (the tab names it). */
fun NotesScreen(vm: NotesViewModel, onBack: (() -> Unit)?, onOpen: (String) -> Unit) {
    val all by vm.notes.collectAsStateWithLifecycle()
    val editing by vm.editing.collectAsStateWithLifecycle()
    val msg by vm.message.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf<String?>(null) }
    var editMode by rememberSaveable { mutableStateOf(false) }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::import) }
    val cs = MaterialTheme.colorScheme
    val list = all.orEmpty()
    val shown = remember(list, query, subject, showHidden) {
        val q = query.trim().lowercase()
        list.filter { (showHidden || !it.hidden) && (subject == null || it.subject == subject) &&
            (q.isEmpty() || it.title.lowercase().contains(q) || it.tags.any { t -> t.lowercase().contains(q) }) }
            .sortedWith(compareByDescending<NoteMeta> { it.lastOpenedAt ?: "" }.thenBy { it.title })
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = if (onBack != null) 4.dp else 20.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Column(Modifier.weight(1f)) {
                if (onBack != null) Text("Study Notes", style = MaterialTheme.typography.headlineSmall)
                Text("${list.count { !it.hidden }} interactive HTML notes", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Stamp(if (editMode) "Done" else "Edit", onClick = { editMode = !editMode }, modifier = Modifier.padding(end = 6.dp))
            Button(onClick = { picker.launch(arrayOf("text/html", "*/*")) }) { Text("+ Import") }
        }
        OutlinedTextField(query, { query = it }, singleLine = true, placeholder = { Text("Search notes") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
        val subjects = list.filter { !it.hidden }.map { it.subject }.distinct()
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { FilterChip(selected = subject == null, onClick = { subject = null }, label = { Text("All") }) }
            items(subjects) { s -> FilterChip(selected = subject == s, onClick = { subject = if (subject == s) null else s }, label = { Text(SubjectNames.en(s)) }) }
            if (editMode && list.any { it.hidden }) item { FilterChip(selected = showHidden, onClick = { showHidden = !showHidden }, label = { Text("Hidden") }) }
        }
        msg?.let { Text(it, color = cs.secondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
        if (all != null && shown.isEmpty()) {
            EmptyState(if (list.isEmpty()) "No notes yet" else "No matches",
                if (list.isEmpty()) "Import an .html note (e.g. a NotebookLM or Gemini interactive page). Quizzes, flip-cards and progress inside it are remembered." else "Try another search or subject.")
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(shown, key = { it.id }) { m ->
                PosterCard(Modifier.clickable { if (editMode) vm.edit(m) else onOpen(m.id) }, shadow = if (m.hidden) null else com.maruf.bcsprostuti.ui.theme.BcsTheme.colors.shadow) {
                    Text(m.title, style = MaterialTheme.typography.titleMedium, color = if (m.hidden) cs.outline else cs.onSurface)
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Stamp(SubjectNames.en(m.subject))
                        when (m.source) {
                            NoteMeta.USER -> {
                                Stamp("Mine", color = cs.primary)
                                if (vm.communityOn) Stamp(
                                    when { m.shareKey != null -> "Shared ✓"; m.keepPrivate || !vm.shareMine -> "Private"; else -> "Sharing…" },
                                    color = if (m.shareKey != null) com.maruf.bcsprostuti.ui.theme.BcsTheme.colors.success else cs.outline,
                                )
                            }
                            NoteMeta.COMMUNITY -> Stamp("Community", color = cs.tertiary)
                            else -> Stamp("Shared", color = cs.secondary)
                        }
                        m.lastOpenedAt?.let { Stamp("Opened " + (com.maruf.bcsprostuti.mistakes.Srs.parse(it)?.atZone(java.time.ZoneId.systemDefault())?.toLocalDate()?.let(Bn::dateShort) ?: "")) }
                        if (m.hidden) Stamp("Hidden", color = cs.outline)
                    }
                    if (editMode) Text("Tap to rename, change subject or ${if (m.source == NoteMeta.USER) "delete" else "hide"}",
                        style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
    editing?.let { m -> NoteEditDialog(m, vm.subjects, vm.communityOn && vm.shareMine, onSave = { t, s, share -> vm.save(m.id, t, s, share) }, onDelete = { vm.delete(m) },
        onToggleHidden = { vm.setHidden(m, !m.hidden); vm.closeEdit() }, onDismiss = vm::closeEdit) }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun NoteEditDialog(
    m: NoteMeta, subjects: List<String>, canShare: Boolean, onSave: (String, String, Boolean) -> Unit, onDelete: () -> Unit,
    onToggleHidden: () -> Unit, onDismiss: () -> Unit,
) {
    var title by remember(m.id) { mutableStateOf(m.title) }
    var share by remember(m.id) { mutableStateOf(!m.keepPrivate) }
    var subject by remember(m.id) { mutableStateOf(m.subject) }
    var confirm by remember(m.id) { mutableStateOf(false) }
    if (confirm) {
        AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Delete this note?") },
            text = { Text("“${m.title}” and its saved progress are removed from this phone." + if (m.shareKey != null) " Others keep their copy." else "") },
            confirmButton = { TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Note details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                Text("Subject", style = MaterialTheme.typography.labelLarge)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { s -> FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(SubjectNames.en(s)) }) }
                }
                if (m.source == NoteMeta.USER && canShare) {
                    if (m.shareKey != null) Text("Shared with everyone ✓", style = MaterialTheme.typography.labelLarge, color = com.maruf.bcsprostuti.ui.theme.BcsTheme.colors.success)
                    else Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Share with everyone", style = MaterialTheme.typography.bodyLarge)
                            Text("Everyone using the app gets this note. Same file twice is never stored.", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        androidx.compose.material3.Switch(checked = share, onCheckedChange = { share = it })
                    }
                }
                if (m.source == NoteMeta.USER) TextButton(onClick = { confirm = true }, contentPadding = PaddingValues(0.dp)) {
                    Text("Delete note", color = MaterialTheme.colorScheme.error)
                } else TextButton(onClick = onToggleHidden, contentPadding = PaddingValues(0.dp)) { Text(if (m.hidden) "Restore (show again)" else "Hide this note") }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(title, subject, share) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

class SubjectNotesViewModel(private val c: AppContainer) : ViewModel() {
    val notes = c.subjectNotes.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val subjects get() = c.config.config.value.subjects

    fun save(id: String, subjectId: String, chapter: String, title: String, body: String, stream: String = "", day: Long = 0L) =
        viewModelScope.launch(Dispatchers.IO) {
            if (body.isBlank()) return@launch
            val d = if (day > 0L) day else c.plan.today()
            c.subjectNotes.save(SubjectNote(id = id, subjectId = subjectId, stream = stream, chapter = chapter, title = title, body = body, day = d))
        }

    fun delete(id: String) = viewModelScope.launch(Dispatchers.IO) { c.subjectNotes.delete(id) }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SubjectNotesScreen(vm: SubjectNotesViewModel) {
    val all by vm.notes.collectAsStateWithLifecycle()
    val subjects = vm.subjects
    var selectedSubject by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<SubjectNote?>(null) }
    var adding by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<SubjectNote?>(null) }
    val cs = MaterialTheme.colorScheme
    val list = all.orEmpty()
    val shown = remember(list, selectedSubject, query) {
        val q = query.trim().lowercase()
        list.filter { n ->
            (selectedSubject == null || n.subjectId == selectedSubject) &&
                (q.isEmpty() || listOf(n.title, n.chapter, n.body, SubjectNames.en(n.subjectId)).any { it.lowercase().contains(q) })
        }
    }

    if (adding || editing != null) {
        val cur = editing
        var subj by remember(cur) { mutableStateOf(cur?.subjectId ?: selectedSubject ?: subjects.firstOrNull()?.id ?: "bangla") }
        var title by remember(cur) { mutableStateOf(cur?.title.orEmpty()) }
        var body by remember(cur) { mutableStateOf(cur?.body.orEmpty()) }
        AlertDialog(
            onDismissRequest = { adding = false; editing = null },
            title = { Text(if (cur == null) "New subject note" else "Edit note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (cur == null) {
                        Text("Subject", style = MaterialTheme.typography.labelLarge)
                        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            subjects.forEach { s ->
                                FilterChip(
                                    selected = subj == s.id,
                                    onClick = { subj = s.id },
                                    label = { Text(SubjectNames.en(s.id)) },
                                )
                            }
                        }
                    } else {
                        Text(SubjectNames.en(cur.subjectId), style = MaterialTheme.typography.labelLarge, color = cs.primary)
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("Topic / heading (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(body, { body = it }, label = { Text("What I learnt / important info *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.save(
                            id = cur?.id.orEmpty(),
                            subjectId = cur?.subjectId ?: subj,
                            chapter = cur?.chapter.orEmpty(),
                            title = title,
                            body = body,
                            stream = cur?.stream.orEmpty(),
                            day = cur?.day ?: 0L,
                        )
                        adding = false; editing = null
                    },
                    enabled = body.isNotBlank(),
                ) { Text(if (cur == null) "Save" else "Update") }
            },
            dismissButton = { TextButton(onClick = { adding = false; editing = null }) { Text("Cancel") } },
        )
    }

    confirmDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete note?") },
            text = { Text("Remove this note from ${SubjectNames.en(target.subjectId)}?") },
            confirmButton = {
                TextButton(onClick = { vm.delete(target.id); confirmDelete = null }) {
                    Text("Delete", color = cs.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 20.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${Bn.num(list.size)} subject reading notes", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
            Button(onClick = { adding = true }) { Text("+ Add Note") }
        }
        OutlinedTextField(
            query, { query = it }, singleLine = true, placeholder = { Text("Search subject notes") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { FilterChip(selected = selectedSubject == null, onClick = { selectedSubject = null }, label = { Text("All") }) }
            items(subjects, key = { it.id }) { s ->
                val count = list.count { it.subjectId == s.id }
                FilterChip(
                    selected = selectedSubject == s.id,
                    onClick = { selectedSubject = if (selectedSubject == s.id) null else s.id },
                    label = { Text(if (count > 0) "${SubjectNames.en(s.id)} (${Bn.num(count)})" else SubjectNames.en(s.id)) },
                )
            }
        }
        if (all != null && shown.isEmpty()) {
            EmptyState(
                if (list.isEmpty()) "No subject notes yet" else "No matches",
                if (list.isEmpty()) "Tap Note on any Reading task on Today, or tap + Add Note here to record what you learnt." else "Try another search or subject.",
            )
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(shown, key = { it.id }) { n ->
                com.maruf.bcsprostuti.weekly.SubjectNoteCard(
                    note = n,
                    showSubject = true,
                    onEdit = { editing = n },
                    onDelete = { confirmDelete = n },
                )
            }
        }
    }
}

/**
 * The Notes tab (bottom bar): Study Notes (HTML), Subject Notes and Quotes on one screen, switched by tabs.
 * The chosen tab is remembered while the app runs.
 */
@Composable
fun NotesHub(
    notes: NotesViewModel,
    quotes: com.maruf.bcsprostuti.quotes.QuotesViewModel,
    subjectNotes: SubjectNotesViewModel,
    onOpen: (String) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        com.maruf.bcsprostuti.ui.components.ScreenHeader("Notes", "Study notes, reading notes and quotes")
        androidx.compose.material3.PrimaryTabRow(
            selectedTabIndex = tab, containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            androidx.compose.material3.Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Study Notes") })
            androidx.compose.material3.Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Subject Notes") })
            androidx.compose.material3.Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Quotes") })
        }
        when (tab) {
            0 -> NotesScreen(notes, onBack = null, onOpen = onOpen)
            1 -> SubjectNotesScreen(subjectNotes)
            else -> com.maruf.bcsprostuti.quotes.QuotesScreen(quotes, onBack = null)
        }
    }
}
