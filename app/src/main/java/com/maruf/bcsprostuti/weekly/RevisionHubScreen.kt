package com.maruf.bcsprostuti.weekly

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.exam.QuizQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class RevisionViewModel(private val c: AppContainer, val weekStart: Long) : ViewModel() {
    val groups = MutableStateFlow<Map<String, Map<String, List<MemoEntry>>>?>(null)
    val practice = MutableStateFlow<Pair<String, List<QuizQuestion>>?>(null)
    val loading = MutableStateFlow(false)

    val editing = MutableStateFlow<EditTarget?>(null)
    val message = MutableStateFlow<String?>(null)
    val pdfCounts = MutableStateFlow<Pair<Int, Int>?>(null)

    init { reload() }
    private fun reload() {
        viewModelScope.launch(Dispatchers.IO) {
            groups.value = c.weekly.revision(weekStart)
            pdfCounts.value = c.weekly.weekCounts(weekStart)
        }
    }

    fun openEdit(ref: String) = viewModelScope.launch(Dispatchers.IO) { editing.value = c.weekly.editTarget(ref) }
    fun closeEdit() { editing.value = null }
    fun saveEdit(ref: String, v: Map<String, String>) = viewModelScope.launch(Dispatchers.IO) {
        if (c.weekly.saveEdit(ref, v)) { editing.value = null; reload() }
    }
    fun deleteItem(ref: String) = viewModelScope.launch(Dispatchers.IO) {
        c.weekly.deleteItem(ref); editing.value = null; reload()
    }

    fun exportPdf(context: android.content.Context, uri: android.net.Uri, includeAll: Boolean) =
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { c.weekly.exportWeekPdf(context, uri, weekStart, includeAll) }
                .onSuccess { message.value = "PDF saved" }
                .onFailure { message.value = "PDF export failed: ${it.message}" }
        }

    fun messageShown() { message.value = null }

    fun practise(title: String, items: List<MemoEntry>) = viewModelScope.launch(Dispatchers.IO) {
        loading.value = true
        practice.value = title to c.weekly.practiceFor(items)
        loading.value = false
    }

    fun close() { practice.value = null }
    fun answer(q: QuizQuestion, chosen: String) = viewModelScope.launch(Dispatchers.IO) { c.exams.recordTap(q, chosen, "Thursday revision") }
}

/**
 * Thursday Revision Hub: everything memorized this week grouped subject → topic, each group with Flashcards + MCQs.
 * Inside a group the items are split by the day they were learned (day tabs, swipe) instead of one long list, and
 * "Hide meanings" turns the hub into a recall test (tap a row to check yourself).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevisionHubScreen(vm: RevisionViewModel, onBack: () -> Unit, onOpenEntries: () -> Unit = {}) {
    val editing by vm.editing.collectAsStateWithLifecycle()
    editing?.let { t -> EditItemDialog(t, onSave = { vm.saveEdit(t.ref, it) }, onDelete = { vm.deleteItem(t.ref) }, onDismiss = vm::closeEdit) }
    val groups by vm.groups.collectAsStateWithLifecycle()
    val practice by vm.practice.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val pdfCounts by vm.pdfCounts.collectAsStateWithLifecycle()
    val msg by vm.message.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(msg) { msg?.let { snack.showSnackbar(Bn.show(it)); vm.messageShown() } }
    val context = androidx.compose.ui.platform.LocalContext.current
    var showPdfChoice by remember { mutableStateOf(false) }
    var pendingIncludeAll by remember { mutableStateOf(false) }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let { vm.exportPdf(context, it, pendingIncludeAll) }
    }
    if (showPdfChoice) {
        val (typedCount, allCount) = pdfCounts ?: (0 to 0)
        WeekPdfDialog(
            weekStart = vm.weekStart,
            typedCount = typedCount,
            allCount = allCount,
            onPickScope = { includeAll ->
                showPdfChoice = false
                pendingIncludeAll = includeAll
                pdfLauncher.launch(WeeklyPdfExporter.defaultFileName(vm.weekStart, includeAll))
            },
            onDismiss = { showPdfChoice = false },
        )
    }
    var editMode by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var covered by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var deck by remember { androidx.compose.runtime.mutableStateOf<Pair<String, List<MemoEntry>>?>(null) }
    deck?.let { (title, items) -> FlashcardDialog(title, items, onClose = { deck = null }) }
    val cs = MaterialTheme.colorScheme
    Box {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Column(Modifier.weight(1f)) {
                    Text("Revision Hub", style = MaterialTheme.typography.headlineSmall)
                    Text("Week of ${Bn.date(LocalDate.ofEpochDay(vm.weekStart))}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.maruf.bcsprostuti.ui.components.Stamp("PDF", onClick = { showPdfChoice = true })
                    com.maruf.bcsprostuti.ui.components.Stamp("My entries", onClick = onOpenEntries)
                    EditToggle(editMode) { editMode = !editMode }
                }
            }
            androidx.compose.material3.FilterChip(
                selected = covered, onClick = { covered = !covered }, modifier = Modifier.padding(start = 8.dp),
                label = { Text(if (covered) "Meanings hidden · tap a row to check" else "Hide meanings (test yourself)") },
            )
        }
        val g = groups
        if (g == null) item { Text("Loading…", color = cs.onSurfaceVariant) }
        else if (g.isEmpty()) item { Text("Nothing memorized or written this week yet.", color = cs.onSurfaceVariant) }
        else g.forEach { (subject, topics) ->
            item { Text(com.maruf.bcsprostuti.content.SubjectNames.en(subject), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
            topics.forEach { (topic, items) ->
                item(key = "$subject/$topic") {
                    val days = remember(items) { items.groupBy { it.day }.toSortedMap().map { (d, xs) -> DayPage(d, xs) } }
                    Surface(shape = RoundedCornerShape(16.dp), color = cs.surfaceContainerLowest, border = BorderStroke(1.dp, cs.outlineVariant)) {
                        Column(Modifier.padding(vertical = 14.dp).fillMaxWidth()) {
                            Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(topic, style = MaterialTheme.typography.titleMedium)
                                    Text("${Bn.num(items.size)} items · ${Bn.num(days.size)} days", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    SmallAction("Flashcards") { deck = topic to items }
                                    SmallAction("MCQ") { vm.practise("$topic — practice", items) }
                                }
                            }
                            if (days.size > 1) DayPager(
                                days, initial = 0, covered = covered, editing = editMode, onEdit = { r -> vm.openEdit(r) },
                                lazyPages = false, padding = 12.dp, modifier = Modifier.padding(top = 8.dp),
                            ) else Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                                items.forEach { m ->
                                    MemoItemView(m, editing = editMode, covered = covered,
                                        onEdit = m.ref.takeIf { it.isNotBlank() }?.let { r -> { vm.openEdit(r) } })
                                }
                            }
                        }
                    }
                }
            }
        }
    if (loading) item { Text("Finding questions…", color = cs.onSurfaceVariant) }
    }
    SnackbarHost(snack, Modifier.align(Alignment.BottomCenter))
    }
    practice?.let { (title, qs) ->
        ModalBottomSheet(onDismissRequest = vm::close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cs.surfaceContainerLowest) {
            QuestionsList(title, qs, onAnswer = { q, c -> vm.answer(q, c) })
        }
    }
}
