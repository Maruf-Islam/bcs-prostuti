package com.maruf.bcsprostuti.weekly

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maruf.bcsprostuti.ui.components.PosterCard
import com.maruf.bcsprostuti.ui.components.Stamp

/** Rating of one card in a flashcard session. */
enum class Rating { AGAIN, HARD, EASY }

/**
 * A flashcard session (pure, so it is testable): cards are shown in order; AGAIN puts the card back [AGAIN_GAP] cards later,
 * HARD puts it at the end, EASY retires it. The session ends when every card was rated EASY (or HARD on its last pass).
 */
class FlashcardSession<T>(items: List<T>) {
    private val queue = ArrayDeque(items)
    private val hardOnce = HashSet<Int>()
    private val ids = HashMap<T, Int>().apply { items.forEachIndexed { i, t -> putIfAbsent(t, i) } }
    val total = items.size
    var done = 0; private set
    var again = 0; private set

    val current: T? get() = queue.firstOrNull()
    val remaining: Int get() = queue.size

    fun rate(r: Rating) {
        val card = queue.removeFirstOrNull() ?: return
        when (r) {
            Rating.AGAIN -> { again++; queue.add(minOf(AGAIN_GAP, queue.size), card) }
            Rating.HARD -> if (hardOnce.add(ids[card] ?: -1)) queue.addLast(card) else done++
            Rating.EASY -> done++
        }
    }

    companion object {
        const val AGAIN_GAP = 3
    }
}

/** Full-screen flashcard deck: front = term, tap to flip (meaning, example, synonyms); Again / Hard / Easy. */
@Composable
fun FlashcardDialog(title: String, items: List<MemoEntry>, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            FlashcardDeck(title, items, onClose)
        }
    }
}

@Composable
fun FlashcardDeck(title: String, items: List<MemoEntry>, onClose: () -> Unit) {
    val session = remember(items) { FlashcardSession(items.shuffled()) }
    var tick by remember { mutableIntStateOf(0) } // recomposition trigger after each rating
    var flipped by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    @Suppress("UNUSED_EXPRESSION") tick
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Flashcards", style = MaterialTheme.typography.headlineSmall)
                Text(title, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
            }
            TextButton(onClick = onClose) { Text("Close") }
        }
        if (session.total > 0) {
            LinearProgressIndicator(progress = { session.done.toFloat() / session.total }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Stamp("${session.done}/${session.total} learned")
                if (session.again > 0) Stamp("Again ×${session.again}", color = cs.primary)
                Stamp("${session.remaining} in queue")
            }
        }
        val card = session.current
        if (card == null) {
            PosterCard {
                Text(if (session.total == 0) "No cards here yet." else "Deck done!", style = MaterialTheme.typography.headlineSmall)
                if (session.total > 0) Text("${session.total} cards · ${session.again} times 'Again'", color = cs.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Button(onClick = onClose) { Text("Finish") }
            }
            return@Column
        }
        val angle by animateFloatAsState(if (flipped) 180f else 0f, tween(280), label = "flip")
        Box(
            Modifier.fillMaxWidth().weight(1f).heightIn(min = 220.dp)
                .graphicsLayer { rotationY = angle; cameraDistance = 12f * density }
                .clickable { flipped = !flipped },
        ) {
            PosterCard(Modifier.fillMaxSize(), container = if (angle > 90f) com.maruf.bcsprostuti.ui.theme.BcsTheme.colors.highlight else cs.surfaceContainerLowest) {
                Column(
                    Modifier.fillMaxSize().graphicsLayer { rotationY = if (angle > 90f) 180f else 0f },
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (angle <= 90f) {
                        Text(card.term, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(10.dp))
                        Text("Tap to reveal", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    } else {
                        Text(card.term, style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        if (card.rows.isNotEmpty()) {
                            // words and idioms: the same labelled rows as their cards (Meaning, বাংলা, Synonyms … / Note, Example)
                            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                card.rows.forEach { r ->
                                    Row {
                                        Text(r.label, style = MaterialTheme.typography.labelMedium, color = cs.secondary, modifier = Modifier.width(84.dp).padding(top = 2.dp))
                                        Text(
                                            r.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f),
                                            color = when (r.label) {
                                                "বাংলা" -> cs.primary
                                                "Synonyms" -> com.maruf.bcsprostuti.ui.theme.BcsTheme.colors.success
                                                "Antonyms" -> cs.error
                                                "Note" -> cs.onSurfaceVariant
                                                else -> cs.onSurface
                                            },
                                            fontStyle = if (r.label == "Example") androidx.compose.ui.text.font.FontStyle.Italic else null,
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(card.answer, style = MaterialTheme.typography.headlineSmall, color = cs.primary, textAlign = TextAlign.Center)
                            if (card.extra.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Text(EntryKind.def(card.kind).notePrefix + card.extra, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            fun rate(r: Rating) { session.rate(r); flipped = false; tick++ }
            OutlinedButton(onClick = { rate(Rating.AGAIN) }, modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error)) { Text("Again") }
            OutlinedButton(onClick = { rate(Rating.HARD) }, modifier = Modifier.weight(1f)) { Text("Hard") }
            Button(onClick = { rate(Rating.EASY) }, modifier = Modifier.weight(1f)) { Text("Easy") }
        }
    }
}
