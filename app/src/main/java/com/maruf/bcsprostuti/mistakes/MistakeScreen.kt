package com.maruf.bcsprostuti.mistakes

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.data.MistakeItem
import com.maruf.bcsprostuti.plan.Tracks
import com.maruf.bcsprostuti.tasks.StatusPill
import com.maruf.bcsprostuti.ui.components.EmptyState
import com.maruf.bcsprostuti.ui.components.ScreenHeader
import com.maruf.bcsprostuti.ui.components.StitchCard
import com.maruf.bcsprostuti.ui.theme.BcsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant

data class MistakeUi(
    val all: List<MistakeItem>,
    val shown: List<MistakeItem>,
    val subjects: List<Pair<String, Int>>,
    val filter: String?,
    val due: Int,
    val mastered: Int,
    val fresh: Int,
    val reviewTaskId: Long,
    /** Mistakes that moved to the question bank (3 right answers on 3 different days). */
    val graduated: Int = 0,
)

/** Export file: same shape as the web mistake bank's export, so the two stay interchangeable. */
@Serializable
data class MistakeExport(val app: String = "bcs-prostuti", val version: Int = 1, val exportedAt: String, val questions: List<MistakeExportItem>)

@Serializable
data class MistakeExportItem(
    val question: String, val options: List<String>, val answer: String, val myAnswer: String, val explanation: String,
    val subject: String, val topic: String, val source: String, val answerSource: String, val addedAt: String,
    val streak: Int, val reviews: Int, val wrongCount: Int, val lastReviewed: String?,
)

class MistakeViewModel(private val c: AppContainer) : ViewModel() {
    private val filter = MutableStateFlow<String?>(null)
    val message = MutableStateFlow<String?>(null)

    val ui: StateFlow<MistakeUi?> = combine(
        c.db.mistakes().observeAll(), filter, c.db.dayPlans().observeAll(), c.graduation.observeCount(),
    ) { all, f, _, graduated ->
        val now = Instant.ofEpochMilli(c.clock.millis())
        val sorted = all.sortedWith(compareByDescending<MistakeItem> { Srs.isDue(it, now) }.thenByDescending { it.wrongCount }.thenByDescending { it.addedAt })
        MistakeUi(
            all = sorted,
            shown = if (f == null) sorted else sorted.filter { it.subject == f },
            subjects = sorted.groupingBy { it.subject }.eachCount().toList().sortedByDescending { it.second },
            filter = f,
            due = all.count { it.options.size >= 2 && Srs.isDue(it, now) },
            mastered = all.count { Srs.status(it) == Srs.STATUS_MASTERED },
            fresh = all.count { Srs.status(it) == Srs.STATUS_NEW },
            reviewTaskId = c.db.tasks().openForTrack(Tracks.REVIEW)?.id ?: 0L,
            graduated = graduated,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFilter(s: String?) { filter.value = s }

    /** Answered in the list by tapping an option: counts as a revision (SRS step), like the review quiz. */
    fun answer(m: MistakeItem, chosen: String) {
        viewModelScope.launch(Dispatchers.IO) {
            c.exams.recordTap(com.maruf.bcsprostuti.exam.QuizBuilder.fromMistake(m), chosen, "ভুল প্রশ্ন")
        }
    }

    fun import(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            message.value = runCatching {
                val text = c.app.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                val r = c.importer.importText("mistakes.json", text)
                "ইমপোর্ট: ${r.summary}" + if (r.problems.isNotEmpty()) " · সমস্যা ${Bn.num(r.problems.size)}টি" else ""
            }.getOrElse { "ইমপোর্ট ব্যর্থ: ${it.message}" }
        }
    }

    fun export(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            message.value = runCatching {
                val items = c.db.mistakes().all().map {
                    MistakeExportItem(it.question, it.options, it.answer, it.myAnswer, it.explanation, it.subject, it.topic, it.source,
                        it.answerSource, it.addedAt, it.streak, it.reviews, it.wrongCount, it.lastReviewed)
                }
                val json = Json { prettyPrint = true; encodeDefaults = true }
                val text = json.encodeToString(MistakeExport.serializer(), MistakeExport(exportedAt = Instant.now().toString(), questions = items))
                c.app.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(text) }
                "এক্সপোর্ট হয়েছে: ${Bn.num(items.size)}টি প্রশ্ন"
            }.getOrElse { "এক্সপোর্ট ব্যর্থ: ${it.message}" }
        }
    }
}

@Composable
fun MistakeScreen(vm: MistakeViewModel, onStartReview: (taskId: Long) -> Unit) {
    val state by vm.ui.collectAsStateWithLifecycle()
    val msg by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(msg) { msg?.let { snackbar.showSnackbar(it); vm.message.value = null } }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::import) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(vm::export) }
    var showAll by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var subject by remember { mutableStateOf<String?>(null) }
    var topic by remember { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(enabled = subject != null) { if (topic != null) topic = null else subject = null }
    val ui = state ?: return

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
            item { ScreenHeader("ভুল প্রশ্ন ব্যাংক", "${Bn.num(ui.all.size)}টি প্রশ্ন") }
            item {
                StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        "আজ রিভিশন: ${Bn.num(ui.due)} · নতুন ${Bn.num(ui.fresh)} · আয়ত্তে ${Bn.num(ui.mastered)}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "আয়ত্তে (পরীক্ষায় যুক্ত): ${Bn.num(ui.graduated)}টি",
                        style = MaterialTheme.typography.labelLarge, color = com.maruf.bcsprostuti.ui.theme.BcsTheme.colors.success,
                    )
                    Text(
                        Bn.show("ঠিক হলে পরের রিভিশন পিছিয়ে যায় (১, ১, ৩, ৭, ২১ দিন)। ভিন্ন ৩ দিনে টানা ৩ বার ঠিক হলে প্রশ্নটি স্বয়ংক্রিয়ভাবে পরীক্ষা (প্রশ্নব্যাংক) সেকশনে চলে যাবে। একই দিনে বারবার ঠিক করলে একবারই গোনা হয়; পরে ভুল করলে আবার এখানে ফিরে আসবে।"),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onStartReview(ui.reviewTaskId) }, enabled = ui.due > 0) { Text("রিভিশন শুরু") }
                        OutlinedButton(onClick = { importer.launch(arrayOf("application/json", "*/*")) }) { Text("ইমপোর্ট") }
                        OutlinedButton(onClick = { exporter.launch("mistakes-${java.time.LocalDate.now()}.json") }) { Text("এক্সপোর্ট") }
                    }
                }
            }
            if (ui.all.isEmpty()) item { EmptyState("কোনো ভুল প্রশ্ন নেই", "ওয়েব ভুল প্রশ্ন ব্যাংকের JSON ইমপোর্ট করুন, বা পরীক্ষায় ভুল করলে এখানে জমা হবে।") }
            val now = java.time.Instant.ofEpochMilli(System.currentTimeMillis())
            when {
                subject == null -> {
                    item { SectionTitle("কোন বিষয়ে বেশি ভুল — এখানে বেশি মনোযোগ দিন") }
                    val bySubject = ui.all.groupBy { it.subject }.toList().sortedByDescending { it.second.size }
                    val max = bySubject.maxOfOrNull { it.second.size } ?: 1
                    items(bySubject, key = { "s-" + it.first }) { (name, list) ->
                        GroupRow(name, list.size, max, list.count { it.options.size >= 2 && Srs.isDue(it, now) }) { subject = name }
                    }
                }
                topic == null -> {
                    item { BackRow(subject!!) { subject = null } }
                    val inSubject = ui.all.filter { it.subject == subject }
                    val byTopic = inSubject.groupBy { it.topic.ifBlank { "অন্যান্য" } }.toList().sortedByDescending { it.second.size }
                    val max = byTopic.maxOfOrNull { it.second.size } ?: 1
                    items(byTopic, key = { "t-" + it.first }) { (name, list) ->
                        GroupRow(name, list.size, max, list.count { it.options.size >= 2 && Srs.isDue(it, now) }) { topic = name }
                    }
                }
                else -> {
                    item { BackRow("$subject › $topic") { topic = null } }
                    // stable order (answering changes due/streak; the list must not jump)
                    val shown = ui.all.filter { it.subject == subject && it.topic.ifBlank { "অন্যান্য" } == topic }.sortedByDescending { it.addedAt }
                    item {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("অপশনে চাপ দিলে রিভিশন হিসেবে গোনা হবে", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { showAll = !showAll }) { Text(if (showAll) "উত্তর লুকান" else "সব উত্তর দেখুন") }
                        }
                    }
                    items(shown, key = { it.id }) { m -> MistakeRow(m, showAll) { chosen -> vm.answer(m, chosen) } }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp))
}

@Composable
private fun BackRow(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onBack).padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("‹  ", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}

/** One subject/topic with its mistake count, a bar relative to the worst one, and how many are due today. */
@Composable
private fun GroupRow(name: String, count: Int, max: Int, due: Int, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("${Bn.num(count)}টি ভুল", style = MaterialTheme.typography.labelLarge, color = BcsTheme.colors.red)
        }
        androidx.compose.material3.LinearProgressIndicator(
            progress = { count.toFloat() / max }, color = BcsTheme.colors.red,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        )
        if (due > 0) Text("আজ রিভিশন বাকি ${Bn.num(due)}টি", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MistakeRow(m: MistakeItem, showAll: Boolean, onAnswer: (String) -> Unit) {
    val colors = BcsTheme.colors
    val status = Srs.status(m)
    val statusColor = when (status) {
        Srs.STATUS_MASTERED -> colors.success
        Srs.STATUS_NEW -> MaterialTheme.colorScheme.primary
        else -> colors.orange
    }
    com.maruf.bcsprostuti.ui.components.McqCard(
        question = m.question, options = m.options, answer = m.answer, explanation = m.explanation,
        modifier = Modifier.padding(horizontal = 16.dp),
        footer = listOf(m.source, m.answerSource).filter { it.isNotBlank() }.joinToString(" · "),
        revealAll = showAll,
        note = {
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(status, statusColor)
                if (m.wrongCount > 1) Text("  ভুল ×${Bn.num(m.wrongCount)}", style = MaterialTheme.typography.labelMedium, color = colors.red)
                if (showAll && m.myAnswer.isNotBlank() && m.myAnswer != m.answer) {
                    Text("  আগে দিয়েছিলেন: ${com.maruf.bcsprostuti.ui.components.unmarked(m.myAnswer)}", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        onAnswer = { chosen, _ -> onAnswer(chosen) },
    )
}
