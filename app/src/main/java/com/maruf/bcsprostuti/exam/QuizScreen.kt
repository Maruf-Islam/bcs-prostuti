package com.maruf.bcsprostuti.exam

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.maruf.bcsprostuti.AppContainer
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.mistakes.Srs
import com.maruf.bcsprostuti.ui.components.EmptyState
import com.maruf.bcsprostuti.ui.components.StitchCard
import com.maruf.bcsprostuti.ui.theme.BcsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuizUi(
    val loading: Boolean = true,
    val questions: List<QuizQuestion> = emptyList(),
    val index: Int = 0,
    val chosen: Map<String, String?> = emptyMap(),
    /** Practice-style: the current question has been answered and its answer is shown. */
    val revealed: Boolean = false,
    val score: Score? = null,
    val startedAt: Long = 0,
)

class QuizViewModel(
    private val c: AppContainer, val mode: String, private val taskId: Long, private val subject: String?,
    private val topic: String? = null, private val exam: String? = null,
) : ViewModel() {
    private val _ui = MutableStateFlow(QuizUi())
    val ui: StateFlow<QuizUi> = _ui

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val qs = if (mode == QuizMode.CUSTOM) c.pendingCustomExam?.let { c.exams.buildCustom(it) }.orEmpty()
            else c.exams.build(mode, subject, topic, exam)
            _ui.value = QuizUi(loading = false, questions = qs, startedAt = c.clock.millis())
        }
    }

    fun choose(option: String) = _ui.update { s ->
        val q = s.questions.getOrNull(s.index) ?: return@update s
        if (s.revealed) s
        else s.copy(chosen = s.chosen + (q.key to option), revealed = !QuizMode.examStyle(mode))
    }

    fun go(delta: Int) = _ui.update { s -> s.copy(index = (s.index + delta).coerceIn(0, s.questions.size - 1), revealed = false) }

    fun next() {
        val s = _ui.value
        if (s.index >= s.questions.size - 1) submit() else go(1)
    }

    fun submit() {
        val s = _ui.value
        if (s.score != null || s.questions.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val score = c.exams.finish(mode, taskId.takeIf { it > 0 }, s.questions, s.chosen, s.startedAt)
            c.afterTaskChange()
            _ui.update { it.copy(score = score, revealed = false) }
        }
    }

    fun completeWithoutQuiz(onDone: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            if (taskId > 0) c.exams.completeWithoutQuiz(taskId)
            c.afterTaskChange()
            launch(Dispatchers.Main) { onDone() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(vm: QuizViewModel, onBack: () -> Unit) {
    val s by vm.ui.collectAsStateWithLifecycle()
    var confirmSubmit by remember { mutableStateOf(false) }
    val examStyle = QuizMode.examStyle(vm.mode)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(QuizMode.label(vm.mode)) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান") } },
            actions = { if (examStyle && s.score == null && !s.loading) ElapsedTimer(s.startedAt) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            windowInsets = WindowInsets(0, 0, 0, 0),
        )
        when {
            s.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            s.score != null -> ResultView(s, s.score!!, onBack)
            s.questions.isEmpty() -> Column(Modifier.fillMaxWidth()) {
                EmptyState(
                    "এখনো প্রশ্ন নেই",
                    if (vm.mode == QuizMode.REVIEW) "আজ রিভিশনের মতো কোনো ভুল প্রশ্ন নেই।"
                    else "এই বিষয়গুলোর প্রশ্নব্যাংক এখনো যোগ হয়নি। বই/প্রশ্নপত্রে পরীক্ষা দিয়ে নিচের বোতামে টিক দিন।",
                )
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
                    Button(onClick = { vm.completeWithoutQuiz(onBack) }) { Text("পরীক্ষা দিয়েছি — টিক দিন") }
                }
            }
            else -> QuestionView(s, vm, examStyle, onSubmit = { confirmSubmit = true })
        }
    }

    if (confirmSubmit) {
        val unanswered = s.questions.count { s.chosen[it.key] == null }
        AlertDialog(
            onDismissRequest = { confirmSubmit = false },
            title = { Text("জমা দেবেন?") },
            text = { Text(if (unanswered > 0) "${Bn.count(unanswered)} প্রশ্নের উত্তর দেননি — সেগুলো বাদ ধরা হবে (নম্বর কাটবে না)।" else "সব প্রশ্নের উত্তর দিয়েছেন।") },
            confirmButton = { TextButton(onClick = { confirmSubmit = false; vm.submit() }) { Text("জমা দিন") } },
            dismissButton = { TextButton(onClick = { confirmSubmit = false }) { Text("আরেকটু দেখি") } },
        )
    }
}

@Composable
private fun ElapsedTimer(startedAt: Long) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val sec = ((now - startedAt) / 1000).coerceAtLeast(0)
    Text(
        "${Bn.num(sec / 60)}:${Bn.digits((sec % 60).toString().padStart(2, '0'))}",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(end = 16.dp),
    )
}

@Composable
private fun QuestionView(s: QuizUi, vm: QuizViewModel, examStyle: Boolean, onSubmit: () -> Unit) {
    val q = s.questions[s.index]
    val chosen = s.chosen[q.key]
    val colors = BcsTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        LinearProgressIndicator(
            progress = { (s.index + 1f) / s.questions.size },
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        )
        Text(
            "প্রশ্ন ${Bn.num(s.index + 1)}/${Bn.num(s.questions.size)}" + if (examStyle) " · উত্তর দিয়েছেন ${Bn.num(s.chosen.values.count { it != null })}" else "",
            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        StitchCard(Modifier.padding(vertical = 10.dp)) {
            Text(Bn.show("${q.subject} · ${q.topic}"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.size(4.dp))
            com.maruf.bcsprostuti.ui.components.MarkedText(q.question, MaterialTheme.typography.titleMedium)
            if (q.source.isNotBlank()) {
                Text(Bn.show(q.source), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
        }
        q.options.forEachIndexed { i, opt ->
            val isChosen = chosen == opt
            val reveal = s.revealed
            val border = when {
                reveal && opt == q.answer -> colors.success
                reveal && isChosen -> colors.red
                isChosen -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            val bg = when {
                reveal && opt == q.answer -> colors.success.copy(alpha = 0.12f)
                reveal && isChosen -> colors.red.copy(alpha = 0.10f)
                isChosen -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLowest
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                border = BorderStroke(if (isChosen || (reveal && opt == q.answer)) 2.dp else 1.dp, border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .heightIn(min = 52.dp)
                    .clickable(role = Role.RadioButton, enabled = !reveal) { vm.choose(opt) },
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${Srs.LETTERS.getOrElse(i) { "${i + 1}" }}.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    com.maruf.bcsprostuti.ui.components.MarkedText(opt, MaterialTheme.typography.bodyLarge, Modifier.padding(start = 10.dp))
                }
            }
        }
        if (s.revealed) {
            Explanation(q, chosen)
        }
        Spacer(Modifier.size(12.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (examStyle) {
                OutlinedButton(onClick = { vm.go(-1) }, enabled = s.index > 0) { Text("আগের") }
                Spacer(Modifier.weight(1f))
                if (s.index < s.questions.size - 1) {
                    Button(onClick = { vm.go(1) }) { Text(if (chosen == null) "এড়িয়ে যান" else "পরের") }
                }
                OutlinedButton(onClick = onSubmit) { Text("জমা দিন") }
            } else {
                Spacer(Modifier.weight(1f))
                if (!s.revealed) {
                    OutlinedButton(onClick = { vm.next() }) { Text("জানি না / পরের") }
                } else {
                    Button(onClick = { vm.next() }) { Text(if (s.index >= s.questions.size - 1) "শেষ করুন" else "পরের প্রশ্ন") }
                }
            }
        }
    }
}

@Composable
private fun Explanation(q: QuizQuestion, chosen: String?) {
    val colors = BcsTheme.colors
    Column(Modifier.padding(top = 8.dp)) {
        com.maruf.bcsprostuti.ui.components.MarkedText(
            if (chosen == q.answer) "সঠিক!" else "সঠিক উত্তর: ${q.answer}",
            MaterialTheme.typography.titleSmall,
            color = if (chosen == q.answer) colors.success else colors.red,
        )
        if (q.explanation.isNotBlank()) com.maruf.bcsprostuti.ui.components.MarkedText(q.explanation, MaterialTheme.typography.bodyMedium)
        if (q.answerSource.isNotBlank()) {
            Text(Bn.show("সূত্র: ${q.answerSource}"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ResultView(s: QuizUi, score: Score, onBack: () -> Unit) {
    val colors = BcsTheme.colors
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            StitchCard(Modifier.padding(vertical = 10.dp)) {
                Text("ফলাফল", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                    "${Bn.digits(formatNet(score.net))} / ${Bn.num(score.total)}  (${Bn.num(score.percent)}%)",
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                )
                Text(
                    "সঠিক ${Bn.num(score.correct)} · ভুল ${Bn.num(score.wrong)} (−${Bn.digits(formatNet(score.wrong * 0.5))}) · বাদ ${Bn.num(score.skipped)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (score.wrong > 0) {
                    Text("ভুলগুলো ভুল প্রশ্ন ব্যাংকে যোগ হয়েছে।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { Button(onClick = onBack) { Text("ঠিক আছে") } }
            }
        }
        val wrong = s.questions.filter { s.chosen[it.key] != null && s.chosen[it.key] != it.answer }
        if (wrong.isNotEmpty()) item { Text("যেগুলো ভুল হয়েছে", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
        items(wrong, key = { it.key }) { q ->
            StitchCard(Modifier.padding(vertical = 5.dp)) {
                com.maruf.bcsprostuti.ui.components.MarkedText(q.question, MaterialTheme.typography.titleSmall)
                com.maruf.bcsprostuti.ui.components.MarkedText("আপনার উত্তর: ${s.chosen[q.key]}", MaterialTheme.typography.bodyMedium, color = colors.red)
                com.maruf.bcsprostuti.ui.components.MarkedText("সঠিক: ${q.answer}", MaterialTheme.typography.bodyMedium, color = colors.success)
                if (q.explanation.isNotBlank()) com.maruf.bcsprostuti.ui.components.MarkedText(q.explanation, MaterialTheme.typography.bodySmall)
            }
        }
        item { Spacer(Modifier.size(24.dp)) }
    }
}

private fun formatNet(v: Double): String = if (v == v.toLong().toDouble()) v.toLong().toString() else "%.1f".format(java.util.Locale.ROOT, v)

