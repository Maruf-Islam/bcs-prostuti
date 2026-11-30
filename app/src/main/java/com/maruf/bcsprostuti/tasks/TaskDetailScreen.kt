package com.maruf.bcsprostuti.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.data.Chapter
import com.maruf.bcsprostuti.data.TaskEntity
import com.maruf.bcsprostuti.data.TaskStatus
import com.maruf.bcsprostuti.plan.TaskType
import com.maruf.bcsprostuti.ui.components.MarkdownText
import com.maruf.bcsprostuti.ui.components.StitchCard
import com.maruf.bcsprostuti.ui.theme.BcsTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(vm: TaskDetailViewModel, onBack: () -> Unit, onStartQuiz: (mode: String, taskId: Long) -> Unit = { _, _ -> }) {
    val task by vm.task.collectAsStateWithLifecycle()
    val kids by vm.children.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    var hideAnswers by remember { mutableStateOf(false) }
    var showSplit by remember { mutableStateOf(false) }
    val t = task

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(Bn.show(t?.title ?: ""), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান") }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        )
        if (t == null) return@Column
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp)) {
            item { StatusCard(t, today, vm) }
            (content as? TaskContent.Quiz)?.let { qc ->
                item {
                    StitchCard(Modifier.padding(vertical = 8.dp)) {
                        Text(
                            if (qc.mode == com.maruf.bcsprostuti.exam.QuizMode.WEEKLY) Bn.show("এই সপ্তাহে যা পড়েছেন তা থেকে প্রশ্ন। প্রতি ভুলে −০.৫, উত্তর না দিলে কাটবে না। শেষে ভুলগুলো ভুল প্রশ্ন ব্যাংকে যাবে।")
                            else "আজ যেসব ভুল প্রশ্ন রিভিশনের সময় হয়েছে। প্রতিটির পর সঠিক উত্তর ও ব্যাখ্যা দেখাবে।",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                            androidx.compose.material3.Button(onClick = { onStartQuiz(qc.mode, t.id) }, enabled = t.status != TaskStatus.DONE) {
                                Text(if (qc.mode == com.maruf.bcsprostuti.exam.QuizMode.WEEKLY) "পরীক্ষা শুরু করুন" else "রিভিশন শুরু করুন")
                            }
                        }
                    }
                }
            }
            if (content !is TaskContent.Quiz) item {
                StepsCard(
                    task = t,
                    kids = kids,
                    onToggle = { id, d -> vm.toggle(id, d) },
                    onSplit = { showSplit = true },
                )
            }
            when (val c = content) {
                is TaskContent.Vocab -> {
                    if (c.sample) item { SampleNote() }
                    items(c.words, key = { it.id }) { w ->
                        StitchCard(Modifier.padding(vertical = 6.dp)) {
                            Text(w.word, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            Text(w.meaningBn, style = MaterialTheme.typography.bodyLarge)
                            if (w.synonyms.isNotEmpty()) LabeledLine("সমার্থক", w.synonyms.joinToString(", "))
                            if (w.antonyms.isNotEmpty()) LabeledLine("বিপরীত", w.antonyms.joinToString(", "))
                        }
                    }
                }
                is TaskContent.Memo -> {
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "নিজেকে যাচাই: উত্তর লুকান",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(checked = hideAnswers, onCheckedChange = { hideAnswers = it })
                        }
                    }
                    if (c.items.any { it.sample }) item { SampleNote() }
                    if (c.items.isEmpty()) {
                        item { InfoText("এই টপিকের আইটেম এখনো যোগ হয়নি। বই থেকে মুখস্থ করে টিক দিন। (ফেজ ২-এ বই থেকে আইটেম আসবে)") }
                    }
                    items(c.items, key = { it.id }) { m -> MemoCard(m.item, m.answer, m.extra, m.sourcePage, m.confidence == "low", hideAnswers) }
                    notes(c.notes)
                }
                is TaskContent.Topic -> {
                    if (c.notes.isEmpty()) {
                        item {
                            InfoText(
                                buildString {
                                    append("নোট এখনো যোগ হয়নি।")
                                    c.topic?.book?.let { append(" সূত্র: ").append(it) }
                                    append("\nপরীক্ষার ধাপটি ফেজ ৩-এ অ্যাপেই হবে; এখন বই/প্রশ্নব্যাংক থেকে অনুশীলন করে টিক দিন।")
                                },
                            )
                        }
                    }
                    notes(c.notes)
                }
                is TaskContent.BookChapter -> {
                    item {
                        StitchCard(Modifier.padding(vertical = 8.dp)) {
                            Text(c.subject?.name ?: "", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            Text(Bn.show(c.chapter?.title ?: t.title), style = MaterialTheme.typography.titleLarge)
                            c.chapter?.sourceBook?.let { LabeledLine("বই", it) }
                            val ch = c.chapter
                            if (ch?.pageStart != null && ch.pageEnd != null) {
                                LabeledLine("পৃষ্ঠা", "${Bn.num(ch.pageStart)}–${Bn.num(ch.pageEnd)}")
                            }
                            if (ch == null) Text("অধ্যায়ের তালিকা এখনো যোগ হয়নি — বই থেকে পরের অধ্যায় পড়ুন।", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    c.chapter?.takeIf { it.notes.isNotBlank() }?.let { notes(listOf(it)) }
                }
                is TaskContent.Routine -> item { RoutineCard(c) }
                else -> {}
            }
        }
    }

    if (showSplit) {
        AlertDialog(
            onDismissRequest = { showSplit = false },
            title = { Text("কয় ভাগে ভাগ করবেন?") },
            text = { Text("ছোট ছোট ধাপে টিক দিলে ব্যস্ত দিনেও অগ্রগতি দেখা যায়।") },
            confirmButton = {
                Row {
                    listOf(2, 3, 4).forEach { n ->
                        TextButton(onClick = { vm.split(n); showSplit = false }) { Text(Bn.num(n)) }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showSplit = false }) { Text("বাতিল") } },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.notes(list: List<Chapter>) {
    items(list, key = { "n-${it.id}" }) { ch ->
        StitchCard(Modifier.padding(vertical = 8.dp)) {
            Text(Bn.show(ch.title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            ch.sourceBook?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(Modifier.size(6.dp))
            MarkdownText(ch.notes)
        }
    }
}

@Composable
private fun RoutineCard(c: TaskContent.Routine) {
    val d = c.day
    StitchCard(Modifier.padding(vertical = 8.dp)) {
        Text(c.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        Text(Bn.show("সপ্তাহ ${Bn.num(c.week.week)} — ${c.week.title}"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text("Day ${Bn.num(d.day)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        d.live?.let { Text("$it — রেকর্ডিং থাকলে দেখে নিন", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 4.dp)) }
        if (c.slot == "vocab" && d.vocab != null && d.vocab.words.isNotEmpty()) {
            Spacer(Modifier.size(8.dp))
            d.vocab.words.forEachIndexed { i, w -> Text("${Bn.num(i + 1)}. $w", style = MaterialTheme.typography.titleMedium) }
            Text(Bn.show("অর্থ, সমার্থক ও বিপরীত শব্দ: VocabVision পৃ. ${d.vocab.pages}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Text("এই দিনের পুরো রুটিন", style = MaterialTheme.typography.titleSmall)
        listOf(
            Triple("মূল পড়া", "main", d.main?.let { it.text to it.pages }),
            Triple("গণিত / মানসিক", "math", d.math?.let { it.text to it.pages }),
            Triple("বাংলা বিরচন", "bangla", d.bangla?.let { it.text to it.pages }),
            Triple("English Vocab", "vocab", d.vocab?.let { (if (it.words.isNotEmpty()) it.words.joinToString(", ") else it.text) to it.pages }),
            Triple("Extra", "extra", d.extra?.let { it.text to it.pages }),
        ).forEach { (label, slot, v) ->
            if (v == null) return@forEach
            val (text, pages) = v
            Text(
                Bn.show("$label — $text" + if (pages.isNotBlank()) " (পৃ. $pages)" else ""),
                style = if (slot == c.slot) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
                color = if (slot == c.slot) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

@Composable
private fun StatusCard(t: TaskEntity, today: Long?, vm: TaskDetailViewModel) {
    val done = t.status == TaskStatus.DONE
    StitchCard(Modifier.padding(vertical = 8.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Checkbox) { vm.toggle(t.id, !done) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = done,
                onCheckedChange = { vm.toggle(t.id, it) },
                colors = CheckboxDefaults.colors(checkedColor = BcsTheme.colors.success),
            )
            Column(Modifier.weight(1f)) {
                Text(if (done) "শেষ হয়েছে" else "শেষ হলে টিক দিন", style = MaterialTheme.typography.titleMedium)
                Text(
                    typeLabel(t) + if (t.mandatory) " · আবশ্যিক" else " · ঐচ্ছিক",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (today != null && !done && t.createdDay < today) {
                val age = (today - t.createdDay).toInt()
                StatusPill("${Bn.num(age)} দিন বকেয়া", ageColor(age, 3))
            }
        }
        if (t.subtitle.isNotBlank()) {
            Text(Bn.show(t.subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun typeLabel(t: TaskEntity) = when (t.type) {
    TaskType.VOCAB -> "শব্দভান্ডার"
    TaskType.MEMO -> "মুখস্থ"
    TaskType.GRAMMAR -> "ইংরেজি গ্রামার"
    TaskType.LITERATURE -> "সাহিত্য"
    TaskType.CHAPTER -> "অধ্যায়"
    TaskType.ROUTINE -> "রুটিন"
    TaskType.EXAM -> "সাপ্তাহিক পরীক্ষা"
    TaskType.REVIEW -> "ভুল প্রশ্ন রিভিশন"
    else -> "কাজ"
}

@Composable
private fun StepsCard(task: TaskEntity, kids: List<TaskEntity>, onToggle: (Long, Boolean) -> Unit, onSplit: () -> Unit) {
    if (kids.isEmpty()) {
        Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.End) {
            OutlinedButton(onClick = onSplit) { Text("ছোট ধাপে ভাগ করুন") }
        }
        return
    }
    StitchCard(Modifier.padding(vertical = 8.dp)) {
        Text("ধাপ", style = MaterialTheme.typography.titleMedium)
        kids.forEach { k ->
            val d = k.status == TaskStatus.DONE
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Checkbox) { onToggle(k.id, !d) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = d,
                    onCheckedChange = { onToggle(k.id, it) },
                    colors = CheckboxDefaults.colors(checkedColor = BcsTheme.colors.success),
                )
                Text(
                    Bn.show(k.title),
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (d) TextDecoration.LineThrough else null,
                )
            }
        }
    }
}

@Composable
private fun MemoCard(item: String, answer: String, extra: String?, page: String?, low: Boolean, hide: Boolean) {
    val revealed = remember { mutableStateMapOf<String, Boolean>() }
    val show = !hide || revealed[item] == true
    StitchCard(Modifier.padding(vertical = 5.dp)) {
        Text(item, style = MaterialTheme.typography.titleMedium)
        if (show) {
            Text(answer, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
            extra?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            page?.let { Text("সূত্র: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (low) Text("যাচাই করুন (low confidence)", style = MaterialTheme.typography.labelSmall, color = BcsTheme.colors.orange)
        } else {
            TextButton(onClick = { revealed[item] = true }) { Text("উত্তর দেখুন") }
        }
    }
}

@Composable
private fun LabeledLine(label: String, value: String) {
    Row(Modifier.padding(top = 4.dp)) {
        Text("$label: ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SampleNote() {
    InfoText("এগুলো নমুনা কনটেন্ট (বই থেকে নয়)। আপনার নিজের তালিকা যোগ হলে নমুনা আর আসবে না।")
}

@Composable
private fun InfoText(text: String) {
    Column(Modifier.padding(vertical = 8.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 10.dp),
        )
    }
}
