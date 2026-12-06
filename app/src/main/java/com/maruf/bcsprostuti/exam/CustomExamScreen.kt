package com.maruf.bcsprostuti.exam

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.bank.ExamFilter
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.bank.QuestionIndex
import com.maruf.bcsprostuti.ui.components.StitchCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class CustomExamViewModel(private val c: AppContainer) : ViewModel() {
    /** High-confidence questions (cached index, exam bodies precomputed). */
    val entries = MutableStateFlow<List<QuestionIndex.Entry>>(emptyList())
    /** Question count per exam chip. */
    val chipCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cfg get() = c.config.config.value

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val high = c.questionIndex.entries().filter { it.meta.confidence == "high" }
            chipCounts.value = QuestionIndex.counts(high, EXAMS)
            entries.value = high
        }
    }

    fun start(spec: CustomExamSpec) {
        c.pendingCustomExam = spec
    }

    companion object {
        val EXAMS = listOf("bcs", "petrobangla", "bcic", ExamFilter.ALL)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomExamScreen(vm: CustomExamViewModel, onBack: () -> Unit, onStart: () -> Unit) {
    val all by vm.entries.collectAsStateWithLifecycle()
    val chipCounts by vm.chipCounts.collectAsStateWithLifecycle()
    val cfg = vm.cfg
    var exam by remember { mutableStateOf("bcs") }
    var countText by remember { mutableStateOf("50") }
    val picked = remember { mutableStateMapOf<String, Set<String>>() } // subject -> topics (empty = all)
    var openSubject by remember { mutableStateOf<String?>(null) }

    // the full dataset is grouped only when the exam chip changes; typing the count or ticking boxes reuses it
    val bySubject = remember(all, exam) { all.asSequence().filter { it.matches(exam) }.map { it.meta }.groupBy { it.subject } }
    val topicCounts = remember(bySubject) {
        bySubject.mapValues { (_, ms) -> ms.groupingBy { it.topic }.eachCount().toList().sortedByDescending { it.second } }
    }
    val count = countText.toIntOrNull()?.coerceIn(1, 500) ?: 0
    val available = picked.keys.associateWith { s ->
        val topics = picked[s].orEmpty()
        if (topics.isEmpty()) bySubject[s].orEmpty().size else topicCounts[s].orEmpty().filter { it.first in topics }.sumOf { it.second }
    }
    val plan = QuizBuilder.allocate(count, picked.keys.associateWith { cfg.subjectByName(it)?.marks ?: 1 }, available)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("নিজের পছন্দের পরীক্ষা") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            windowInsets = WindowInsets(0, 0, 0, 0),
        )
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
            item {
                Text("কোন পরীক্ষার প্রশ্ন থেকে?", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomExamViewModel.EXAMS.forEach { id ->
                        val n = chipCounts[id] ?: 0
                        FilterChip(selected = exam == id, onClick = { exam = id }, label = { Text("${ExamFilter.label(id, cfg)} (${Bn.num(n)})") })
                    }
                }
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("প্রশ্ন সংখ্যা", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = countText, onValueChange = { v -> countText = v.filter { it.isDigit() }.take(3) },
                        singleLine = true, modifier = Modifier.width(110.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("বিষয় বাছুন (নম্বরের অনুপাতে প্রশ্ন ভাগ হবে)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        if (picked.size == bySubject.size) picked.clear() else bySubject.keys.forEach { if (it !in picked) picked[it] = emptySet() }
                    }) { Text(if (picked.size == bySubject.size && picked.isNotEmpty()) "সব বাদ" else "সব") }
                }
            }
            items(cfg.subjects.filter { bySubject.containsKey(it.name) }, key = { it.id }) { s ->
                val on = s.name in picked
                val topics = topicCounts[s.name].orEmpty()
                StitchCard(Modifier.padding(vertical = 4.dp)) {
                    Row(Modifier.fillMaxWidth().clickable { if (on) picked.remove(s.name) else picked[s.name] = emptySet() }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = on, onCheckedChange = { if (it) picked[s.name] = emptySet() else picked.remove(s.name) })
                        Column(Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${Bn.num(s.marks)} নম্বর · ${Bn.num(bySubject[s.name].orEmpty().size)}টি প্রশ্ন" +
                                    (plan[s.name]?.let { " · এই পরীক্ষায় ${Bn.num(it)}টি" } ?: ""),
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (on) TextButton(onClick = { openSubject = if (openSubject == s.name) null else s.name }) {
                            Text(if (picked[s.name].isNullOrEmpty()) "সব টপিক ▾" else "${Bn.num(picked[s.name]!!.size)}টি টপিক ▾")
                        }
                    }
                    if (on && openSubject == s.name) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            topics.forEach { (t, n) ->
                                val sel = t in picked[s.name].orEmpty()
                                FilterChip(selected = sel, onClick = {
                                    val cur = picked[s.name].orEmpty()
                                    picked[s.name] = if (sel) cur - t else cur + t
                                }, label = { Text("$t (${Bn.num(n)})") })
                            }
                        }
                    }
                }
            }
            item {
                val total = plan.values.sum()
                Text(
                    if (picked.isEmpty()) "কমপক্ষে একটি বিষয় বাছুন" else Bn.show("মোট ${Bn.num(total)}টি প্রশ্ন হবে · প্রতি ভুলে −০.৫") +
                        if (total < count) " (বাছাই করা অংশে এর বেশি প্রশ্ন নেই)" else "",
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp),
                )
                Button(
                    onClick = { vm.start(CustomExamSpec(exam, count, picked.toMap())); onStart() },
                    enabled = picked.isNotEmpty() && plan.values.sum() > 0,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) { Text("পরীক্ষা শুরু করুন") }
            }
        }
    }
}
