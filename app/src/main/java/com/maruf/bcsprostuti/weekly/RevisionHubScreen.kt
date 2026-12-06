package com.maruf.bcsprostuti.weekly

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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

    init { reload() }
    private fun reload() { viewModelScope.launch(Dispatchers.IO) { groups.value = c.weekly.revision(weekStart) } }

    fun openEdit(ref: String) = viewModelScope.launch(Dispatchers.IO) { editing.value = c.weekly.editTarget(ref) }
    fun closeEdit() { editing.value = null }
    fun saveEdit(ref: String, v: Map<String, String>) = viewModelScope.launch(Dispatchers.IO) {
        if (c.weekly.saveEdit(ref, v)) { editing.value = null; groups.value = c.weekly.revision(weekStart) }
    }
    fun deleteItem(ref: String) = viewModelScope.launch(Dispatchers.IO) {
        c.weekly.deleteItem(ref); editing.value = null; groups.value = c.weekly.revision(weekStart)
    }

    fun practise(title: String, items: List<MemoEntry>) = viewModelScope.launch(Dispatchers.IO) {
        loading.value = true
        practice.value = title to c.weekly.practiceFor(items)
        loading.value = false
    }

    fun close() { practice.value = null }
    fun answer(q: QuizQuestion, chosen: String) = viewModelScope.launch(Dispatchers.IO) { c.exams.recordTap(q, chosen, "বৃহস্পতিবার রিভিশন") }
}

/** Thursday Revision Hub: everything memorized this week grouped subject → topic, each group with matching MCQs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevisionHubScreen(vm: RevisionViewModel, onBack: () -> Unit, onOpenEntries: () -> Unit = {}) {
    val editing by vm.editing.collectAsStateWithLifecycle()
    editing?.let { t -> EditItemDialog(t, onSave = { vm.saveEdit(t.ref, it) }, onDelete = { vm.deleteItem(t.ref) }, onDismiss = vm::closeEdit) }
    val groups by vm.groups.collectAsStateWithLifecycle()
    val practice by vm.practice.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    val cs = MaterialTheme.colorScheme
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "ফিরে যান") }
                Column(Modifier.weight(1f)) {
                    Text("রিভিশন হাব", style = MaterialTheme.typography.headlineSmall)
                    Text("সপ্তাহ: ${Bn.show(Bn.date(LocalDate.ofEpochDay(vm.weekStart)))} থেকে", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                SmallAction("আমার লেখা", onOpenEntries)
            }
        }
        val g = groups
        if (g == null) item { Text("লোড হচ্ছে…", color = cs.onSurfaceVariant) }
        else if (g.isEmpty()) item { Text("এই সপ্তাহে এখনো কিছু মুখস্থ বা লেখা হয়নি।", color = cs.onSurfaceVariant) }
        else g.forEach { (subject, topics) ->
            item { Text(subject, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
            topics.forEach { (topic, items) ->
                item(key = "$subject/$topic") {
                    val key = "$subject/$topic"
                    val open = expanded[key] ?: false
                    Surface(shape = RoundedCornerShape(16.dp), color = cs.surfaceContainerLowest, border = BorderStroke(1.dp, cs.outlineVariant)) {
                        Column(Modifier.padding(14.dp).fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(topic, style = MaterialTheme.typography.titleMedium)
                                    Text("${Bn.num(items.size)}টি", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                }
                                SmallAction("MCQ") { vm.practise("$topic — অনুশীলন", items) }
                            }
                            val shown = if (open) items else items.take(6)
                            shown.forEach { m ->
                                MemoItemView(if (open || m.kind == EntryKind.PREP) m else m.copy(extra = ""), Modifier.padding(top = 8.dp),
                                    onEdit = m.ref.takeIf { it.isNotBlank() }?.let { r -> { vm.openEdit(r) } })
                            }
                            if (items.size > 6) TextButton(onClick = { expanded[key] = !open }, contentPadding = PaddingValues(0.dp)) {
                                Text(if (open) "কম দেখান" else "সব ${Bn.num(items.size)}টি দেখুন")
                            }
                        }
                    }
                }
            }
        }
        if (loading) item { Text("প্রশ্ন খোঁজা হচ্ছে…", color = cs.onSurfaceVariant) }
    }
    practice?.let { (title, qs) ->
        ModalBottomSheet(onDismissRequest = vm::close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cs.surfaceContainerLowest) {
            QuestionsList(title, qs, onAnswer = { q, c -> vm.answer(q, c) })
        }
    }
}
