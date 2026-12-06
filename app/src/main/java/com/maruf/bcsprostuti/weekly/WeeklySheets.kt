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
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.text.withStyle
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
            is WSheet.Stack -> StackSheet(sheet, vm)
            is WSheet.Questions -> QuestionsList(sheet.title, sheet.questions, onAnswer = vm::answer)
            is WSheet.Prompts -> PromptsSheet(sheet, vm)
        }
    }
    val editing by vm.editing.collectAsState()
    editing?.let { t -> EditItemDialog(t, onSave = { vm.saveEdit(t.ref, it) }, onDelete = { vm.deleteItem(t.ref) }, onDismiss = vm::closeEdit) }
}

/**
 * One memorized item on one line: **term** : meaning, extra (synonyms / English meaning / "উদাহরণ: …" for prepositions);
 * ✏️ opens the edit dialog when [onEdit] is given.
 */
@Composable
fun MemoItemView(m: MemoEntry, modifier: Modifier = Modifier, onEdit: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    val d = EntryKind.def(m.kind)
    val text = androidx.compose.ui.text.buildAnnotatedString {
        withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = cs.onSurface)) { append(m.term) }
        withStyle(androidx.compose.ui.text.SpanStyle(color = cs.outline)) { append(" : ") }
        withStyle(androidx.compose.ui.text.SpanStyle(color = cs.primary)) { append(m.answer) }
        if (m.extra.isNotBlank()) withStyle(
            androidx.compose.ui.text.SpanStyle(
                color = cs.onSurfaceVariant,
                fontStyle = if (m.kind == EntryKind.PREP) androidx.compose.ui.text.font.FontStyle.Italic else null,
            ),
        ) { append(", " + d.notePrefix + m.extra) }
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(vertical = 4.dp))
        if (onEdit != null) IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "সম্পাদনা", tint = cs.outline) }
    }
}

/** Edit dialog pre-filled with the item's fields; delete asks once more. */
@Composable
fun EditItemDialog(t: EditTarget, onSave: (Map<String, String>) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val values = remember(t.ref) { androidx.compose.runtime.mutableStateMapOf<String, String>().apply { t.fields.forEach { put(it.key, it.value) } } }
    var confirmDelete by remember(t.ref) { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(t.deleteLabel + "?") },
            text = { Text("“${t.fields.firstOrNull()?.value.orEmpty()}” — নিশ্চিত?") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(t.deleteLabel, color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("না") } },
        )
        return
    }
    val ok = t.fields.filter { it.required }.all { values[it.key].orEmpty().isNotBlank() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                t.fields.forEach { f ->
                    OutlinedTextField(
                        values[f.key].orEmpty(), { values[f.key] = it }, label = { Text(f.label + if (f.required) " *" else "") },
                        placeholder = f.hint.takeIf { it.isNotBlank() }?.let { h -> { Text(h) } }, modifier = Modifier.fillMaxWidth(),
                    )
                }
                TextButton(onClick = { confirmDelete = true }, contentPadding = PaddingValues(0.dp)) {
                    Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error)
                    Text(" " + t.deleteLabel, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(values.toMap()) }, enabled = ok) { Text("সংরক্ষণ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
    )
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
    var bulk by rememberSaveable { mutableStateOf(false) }
    var bulkText by rememberSaveable { mutableStateOf("") }
    val parsed = remember(bulkText) { EntryParser.parse(bulkText) }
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    androidx.compose.material3.FilterChip(selected = !bulk, onClick = { bulk = false }, label = { Text("একটি করে") })
                    androidx.compose.material3.FilterChip(selected = bulk, onClick = { bulk = true }, label = { Text("একসাথে পেস্ট") })
                }
                if (!bulk) {
                    OutlinedTextField(term, { term = it }, label = { Text(d.termLabel + " *") }, singleLine = true,
                        placeholder = d.termHint.takeIf { it.isNotBlank() }?.let { h -> { Text(h) } },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth().focusRequester(termFocus))
                    OutlinedTextField(answer, { answer = it }, label = { Text(d.answerLabel + " *") }, singleLine = true,
                        placeholder = d.answerHint.takeIf { it.isNotBlank() }?.let { h -> { Text(h) } },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text(d.noteLabel) },
                        placeholder = d.noteHint.takeIf { it.isNotBlank() }?.let { h -> { Text(h) } }, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(
                        "প্রতি লাইনে একটি: ${d.termLabel} | ${d.answerLabel} | ${d.noteLabel.substringBefore(" (")}" +
                            (d.termHint.takeIf { it.isNotBlank() }?.let { "\n" + "যেমন: " + (if (d.kind == EntryKind.PREP) "Abide by | মেনে চলা | We must abide by the rules." else "শব্দ | উত্তর | নোট") } ?: ""),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(bulkText, { bulkText = it }, label = { Text("এখানে পেস্ট করুন") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    if (parsed.bad.isNotEmpty()) Text("${Bn.num(parsed.bad.size)}টি লাইন বোঝা যায়নি (| দিয়ে অন্তত দুটি অংশ লাগবে): ${parsed.bad.first().take(40)}",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${Bn.num(entries.size)}/${Bn.num(d.perDay)} লেখা হয়েছে", style = MaterialTheme.typography.labelLarge,
                        color = if (entries.size >= d.perDay) BcsTheme.colors.success else MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    if (!bulk) Button(onClick = ::add, enabled = term.isNotBlank() && answer.isNotBlank()) { Text("যোগ করুন") }
                    else Button(onClick = { vm.addBulk(t.id, parsed.items); bulkText = "" }, enabled = parsed.items.isNotEmpty()) {
                        Text("যোগ করুন (${Bn.num(parsed.items.size)})")
                    }
                }
            }
        }
        items(entries.reversed(), key = { it.id }) { e ->
            MemoItemView(
                MemoEntry(e.kind, e.term, e.answer, e.note, e.day, "entry:${e.id}"),
                Modifier.padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                onEdit = { vm.openEdit("entry:${e.id}") },
            )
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
private fun StackSheet(s: WSheet.Stack, vm: WeeklyTodayViewModel) {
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
                MemoItemView(m, Modifier.padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    onEdit = m.ref.takeIf { it.isNotBlank() }?.let { r -> { vm.openEdit(r) } })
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

