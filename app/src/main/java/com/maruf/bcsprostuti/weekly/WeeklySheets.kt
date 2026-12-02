package com.maruf.bcsprostuti.weekly

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.data.TaskStatus
import com.maruf.bcsprostuti.exam.QuizBuilder
import com.maruf.bcsprostuti.exam.QuizQuestion
import com.maruf.bcsprostuti.ui.components.McqCard
import com.maruf.bcsprostuti.ui.theme.BcsTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklySheet(sheet: WSheet, vm: WeeklyTodayViewModel) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = vm::closeSheet, sheetState = state, containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        when (sheet) {
            is WSheet.Input -> InputSheet(sheet, vm)
            is WSheet.Stack -> StackSheet(sheet)
            is WSheet.Questions -> QuestionsList(sheet.title, sheet.questions, onAnswer = vm::answer)
            is WSheet.Prompts -> PromptsSheet(sheet, vm)
        }
    }
}

@Composable
private fun SheetHeader(title: String, sub: String?) {
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        sub?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

// ---------------- typed entries ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InputSheet(s: WSheet.Input, vm: WeeklyTodayViewModel) {
    val t = s.task
    val d = EntryKind.def(t.ref)
    val entries by vm.entries(t.id).collectAsState(initial = emptyList())
    var term by rememberSaveable { mutableStateOf("") }
    var answer by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var confirmShort by remember { mutableStateOf(false) }
    val termFocus = remember { FocusRequester() }
    val open = t.status == TaskStatus.OPEN
    fun add() {
        if (term.isBlank() || answer.isBlank()) return
        vm.addEntry(t.id, term, answer, note); term = ""; answer = ""; note = ""
        runCatching { termFocus.requestFocus() }
    }
    if (confirmShort) AlertDialog(
        onDismissRequest = { confirmShort = false },
        title = { Text("কম লেখা হয়েছে") },
        text = { Text("লক্ষ্য ${Bn.num(d.perDay)}টি, লিখেছেন ${Bn.num(entries.size)}টি। তবুও শেষ করবেন?") },
        confirmButton = { TextButton(onClick = { confirmShort = false; vm.complete(t.id) }) { Text("শেষ করুন") } },
        dismissButton = { TextButton(onClick = { confirmShort = false }) { Text("আরও লিখি") } },
    )
    LazyColumn(Modifier.imePadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { SheetHeader(Bn.show(t.title), "যা মুখস্থ করলেন তা এখানে লিখে রাখুন — বৃহস্পতিবারের রিভিশন ও শুক্রবারের পরীক্ষা এগুলো থেকেই হবে।") }
        if (open && d.subject == "bangla" && entries.isEmpty()) item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("আজকের টপিক বদলাতে চান?", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EntryKind.BANGLA.filter { it != t.ref }.forEach { k ->
                        TextButton(onClick = { vm.swap(t, k) }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text(EntryKind.def(k).name) }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
            }
        }
        if (open) item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(term, { term = it }, label = { Text(d.termLabel) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth().focusRequester(termFocus))
                OutlinedTextField(answer, { answer = it }, label = { Text(d.answerLabel) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("নোট / উদাহরণ (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${Bn.num(entries.size)}/${Bn.num(d.perDay)} লেখা হয়েছে", style = MaterialTheme.typography.labelLarge,
                        color = if (entries.size >= d.perDay) BcsTheme.colors.success else MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    Button(onClick = ::add, enabled = term.isNotBlank() && answer.isNotBlank()) { Text("যোগ করুন") }
                }
            }
        }
        items(entries.reversed(), key = { it.id }) { e ->
            Row(Modifier.padding(horizontal = 20.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${e.term} → ${e.answer}", style = MaterialTheme.typography.bodyLarge)
                    if (e.note.isNotBlank()) Text(e.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (open) IconButton(onClick = { vm.deleteEntry(e.id) }) { Icon(Icons.Filled.Delete, "মুছুন", tint = MaterialTheme.colorScheme.outline) }
            }
        }
        if (open) item {
            Column(Modifier.padding(20.dp)) {
                Button(
                    onClick = { if (entries.size >= d.perDay) vm.complete(t.id) else confirmShort = true },
                    enabled = entries.isNotEmpty(), modifier = Modifier.fillMaxWidth(),
                ) { Text("আজকের অংশ শেষ") }
                if (entries.isEmpty()) Text("অন্তত একটি লিখলে তবেই শেষ করা যাবে।", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

// ---------------- stack drawer ----------------

@Composable
private fun StackSheet(s: WSheet.Stack) {
    val total = s.days.sumOf { it.items.size }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { SheetHeader(Bn.show(s.task.title), "এই সপ্তাহের স্ট্যাক: মোট ${Bn.num(total)}টি — আগে আজকেরগুলো, তারপর আগের দিনগুলো ঝালিয়ে নিন।") }
        s.days.sortedByDescending { it.isToday }.forEach { d ->
            item {
                Surface(color = if (d.isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text((if (d.isToday) "আজ · " else "") + Week.dayName(d.day) + " · ${Bn.num(d.items.size)}টি", style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
                }
            }
            items(d.items) { m ->
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    Text(m.term, style = MaterialTheme.typography.titleSmall)
                    Text(m.answer, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    if (m.extra.isNotBlank()) Text(m.extra, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ---------------- questions ----------------

@Composable
fun QuestionsList(title: String, questions: List<QuizQuestion>, onAnswer: (QuizQuestion, String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        item { SheetHeader(title, "${Bn.num(questions.size)}টি প্রশ্ন · অপশনে চাপ দিলে ঠিক/ভুল ও ব্যাখ্যা দেখাবে · ভুল হলে ভুল প্রশ্নের তালিকায় যাবে") }
        items(questions, key = { it.key }) { q ->
            McqCard(
                question = q.question, options = q.options, answer = q.answer, explanation = q.explanation,
                header = q.source, footer = q.answerSource, onAnswer = { chosen, _ -> onAnswer(q, chosen) },
            )
        }
    }
}

@Composable
private fun PromptsSheet(s: WSheet.Prompts, vm: WeeklyTodayViewModel) {
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
        item { SheetHeader("আজকের ৫টি ভুল প্রশ্ন", "আগে ভুল করেছিলেন — আবার উত্তর দিন। ঠিক হলে পরের রিভিশন পিছিয়ে যায়।") }
        items(s.items, key = { it.id }) { m ->
            val q = QuizBuilder.fromMistake(m)
            McqCard(
                question = q.question, options = q.options, answer = q.answer, explanation = q.explanation,
                header = (if (m.id in s.answered) "✓ আজ উত্তর দিয়েছেন · " else "") + m.subject, footer = m.source,
                onAnswer = { chosen, _ -> vm.answerPrompt(m, chosen) },
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

