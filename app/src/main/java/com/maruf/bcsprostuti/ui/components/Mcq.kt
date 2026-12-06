package com.maruf.bcsprostuti.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.mistakes.Srs
import com.maruf.bcsprostuti.ui.theme.BcsTheme

private val U = Regex("<u>(.*?)</u>", RegexOption.DOT_MATCHES_ALL)

/** Content text with "<u>…</u>" marks (underlined words in the book) -> underlined, coloured, semibold. */
fun marked(text: String, accent: Color): AnnotatedString = buildAnnotatedString {
    val s = Bn.show(text)
    var i = 0
    for (m in U.findAll(s)) {
        append(s.substring(i, m.range.first))
        withStyle(SpanStyle(textDecoration = TextDecoration.Underline, color = accent, fontWeight = FontWeight.SemiBold)) {
            append(m.groupValues[1])
        }
        i = m.range.last + 1
    }
    append(s.substring(i))
}

/** Same text without the marks (for one-line labels). */
fun unmarked(text: String): String = Bn.show(text.replace("<u>", "").replace("</u>", ""))

@Composable
fun MarkedText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
) {
    val accent = MaterialTheme.colorScheme.secondary
    Text(
        remember(text, accent, Bn.latin) { marked(text, accent) },
        style = style, color = color, modifier = modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    )
}

/**
 * One MCQ you can answer by tapping an option: right/wrong, the correct option and the explanation appear
 * at once. Answers stay hidden until then, unless [revealAll] ("সব উত্তর দেখুন").
 * [onAnswer] gets the first tap only.
 */
@Composable
fun McqCard(
    question: String,
    options: List<String>,
    answer: String,
    explanation: String,
    modifier: Modifier = Modifier,
    header: String = "",
    footer: String = "",
    revealAll: Boolean = false,
    note: (@Composable () -> Unit)? = null,
    /** Doubtful question: the user verifies it by tapping the right option ([onCorrect]). */
    needsCorrection: Boolean = false,
    /** Already verified by the user. */
    corrected: Boolean = false,
    onCorrect: ((answer: String) -> Unit)? = null,
    /** Full manual fix: corrected question text, options and the right option. */
    onEdit: ((question: String, options: List<String>, answer: String) -> Unit)? = null,
    onAnswer: ((chosen: String, right: Boolean) -> Unit)? = null,
) {
    var editDialog by rememberSaveable(question) { mutableStateOf(false) }
    if (editDialog && onEdit != null) {
        EditMcqDialog(question, options, answer, onDismiss = { editDialog = false }) { q, o, a -> editDialog = false; onEdit(q, o, a) }
    }
    val colors = BcsTheme.colors
    var chosen by rememberSaveable(question) { mutableStateOf<String?>(null) }
    var shown by rememberSaveable(question) { mutableStateOf(false) }
    var editing by rememberSaveable(question) { mutableStateOf(false) }
    val fixMode = onCorrect != null && (needsCorrection || editing)
    val reveal = !fixMode && (revealAll || chosen != null || shown)
    StitchCard(modifier.padding(vertical = 6.dp)) {
        if (header.isNotBlank()) Text(Bn.show(header), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        if (fixMode) {
            Surface(shape = RoundedCornerShape(10.dp), color = colors.orange.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(if (editing) "Change answer" else "Needs correction", style = MaterialTheme.typography.titleSmall, color = colors.orange)
                    MarkedText("Book / current answer: $answer", MaterialTheme.typography.bodySmall)
                    if (explanation.isNotBlank()) MarkedText(explanation, MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Check it and tap the right option — it is saved as the answer. If no option is right, two are, or a word is wrong, use 'Edit question/options'.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        MarkedText(question, MaterialTheme.typography.titleSmall)
        options.forEachIndexed { i, opt ->
            val isChosen = !fixMode && chosen == opt
            val right = reveal && opt == answer
            val current = fixMode && opt == answer
            val border = when {
                current -> colors.orange
                right -> colors.success
                isChosen -> colors.red
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            val bg = when {
                right -> colors.success.copy(alpha = 0.12f)
                isChosen -> colors.red.copy(alpha = 0.10f)
                else -> MaterialTheme.colorScheme.surfaceContainerLowest
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(if (right || isChosen || current) 2.dp else 1.dp, border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .heightIn(min = 46.dp)
                    .clickable(role = Role.Button, enabled = fixMode || !reveal) {
                        if (fixMode) {
                            editing = false
                            onCorrect?.invoke(opt)
                        } else {
                            chosen = opt
                            onAnswer?.invoke(opt, opt == answer)
                        }
                    },
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${Srs.LETTERS.getOrElse(i) { "${i + 1}" }}.", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    MarkedText(opt, MaterialTheme.typography.bodyMedium, Modifier.padding(start = 8.dp).weight(1f))
                    if (right) Text("✓", style = MaterialTheme.typography.titleSmall, color = colors.success)
                    else if (isChosen) Text("✗", style = MaterialTheme.typography.titleSmall, color = colors.red)
                }
            }
        }
        if (fixMode) {
            Row(Modifier.align(Alignment.End)) {
                if (onEdit != null) TextButton(onClick = { editDialog = true }) { Text("Edit question/options") }
                if (editing) TextButton(onClick = { editing = false }) { Text("Cancel") }
            }
        } else if (!reveal) {
            TextButton(onClick = { shown = true }, modifier = Modifier.align(Alignment.End)) {
                Text(if (options.isEmpty()) "Show answer" else "Reveal without answering")
            }
        } else {
            Column(Modifier.padding(top = 6.dp)) {
                when {
                    chosen == null -> if (options.isEmpty()) MarkedText("Answer: $answer", MaterialTheme.typography.bodyMedium, color = colors.success)
                    chosen == answer -> Text("Correct!", style = MaterialTheme.typography.titleSmall, color = colors.success)
                    else -> MarkedText("Wrong — right answer: $answer", MaterialTheme.typography.titleSmall, color = colors.red)
                }
                if (explanation.isNotBlank()) {
                    MarkedText(explanation, MaterialTheme.typography.bodySmall, Modifier.padding(top = 2.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (footer.isNotBlank()) {
                    Text(Bn.show(footer), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (corrected && !fixMode) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("✓ Your verified answer", style = MaterialTheme.typography.labelSmall, color = colors.success, modifier = Modifier.weight(1f))
                if (onCorrect != null) TextButton(onClick = { editing = true }) { Text("Change") }
            }
        }
        note?.invoke()
    }
}

/** Edit a doubtful MCQ by hand: question text, options (2–4) and which one is right. */
@Composable
private fun EditMcqDialog(
    question: String,
    options: List<String>,
    answer: String,
    onDismiss: () -> Unit,
    onSave: (String, List<String>, String) -> Unit,
) {
    var q by remember { mutableStateOf(question) }
    val opts = remember { androidx.compose.runtime.mutableStateListOf(*(options + List((4 - options.size).coerceAtLeast(0)) { "" }).toTypedArray()) }
    var right by remember { mutableStateOf(options.indexOf(answer).coerceAtLeast(0)) }
    val clean = opts.map { it.trim() }
    val ok = q.isNotBlank() && clean[right].isNotBlank() && clean.filter { it.isNotBlank() }.let { it.size >= 2 && it.size == it.distinct().size }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit question") },
        text = {
            Column(Modifier.androidx_verticalScroll()) {
                androidx.compose.material3.OutlinedTextField(q, { q = it }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth())
                Text("Tap the circle left of the right option. Text inside <u>…</u> shows underlined.", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                opts.forEachIndexed { i, o ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.RadioButton(selected = right == i, onClick = { right = i })
                        androidx.compose.material3.OutlinedTextField(o, { opts[i] = it }, label = { Text(Srs.LETTERS.getOrElse(i) { "${i + 1}" }) },
                            modifier = Modifier.weight(1f), singleLine = false)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = ok, onClick = { onSave(q.trim(), clean.filter { it.isNotBlank() }, clean[right]) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun Modifier.androidx_verticalScroll(): Modifier =
    this.then(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()))
