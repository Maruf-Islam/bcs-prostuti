package com.maruf.bcsprostuti.weekly

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.ui.theme.BcsTheme

/** আজ for the weekly-stack routine: status bar, অসমাপ্ত banner, phase card, memorizing + reading cards, drawers. */
@Composable
fun WeeklyTodayScreen(
    vm: WeeklyTodayViewModel,
    onOpenRevision: (Long) -> Unit,
    onOpenEntries: () -> Unit = {},
    onStartExam: (Long) -> Unit,
    onStartReview: (Long) -> Unit,
    setupCard: @Composable () -> Unit = {},
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val sheet by vm.sheet.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snack.showSnackbar(Bn.show(it)); vm.messageShown() } }
    val u = ui ?: return

    Box {
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { StatusBar(u, onPrompts = vm::openPrompts) }
            item { setupCard() }
            if (u.waiting) {
                item { StartCard(onToday = { vm.start(0) }, onSaturday = { vm.start(-1) }) }
                return@LazyColumn
            }
            if (u.backlog.isNotEmpty()) item {
                BacklogBanner(u, vm, onStartExam, onOpenRevision, onStartReview)
            }
            item { PhaseCard(u, vm, onOpenRevision, onStartExam) }
            if (u.memorize.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { SectionTitle("মুখস্থ", "আজকের নতুন — বুধবার পর্যন্ত আগের দিনগুলোর সাথে জমা হয়") }
                        SmallAction("আমার লেখা ✏️", onOpenEntries)
                    }
                }
                u.memorize.forEach { r -> item(key = r.task.id) { TaskCard(r, vm, onOpenRevision, onStartExam, onStartReview) } }
            }
            if (u.reading.isNotEmpty()) {
                item { SectionTitle("পড়া", "সকাল ও রাতের স্লট — সূচিপত্র ধরে ধারাবাহিকভাবে") }
                u.reading.forEach { r -> item(key = r.task.id) { TaskCard(r, vm, onOpenRevision, onStartExam, onStartReview) } }
            }
            if (u.others.isNotEmpty()) {
                item { SectionTitle("ঐচ্ছিক", null) }
                u.others.forEach { r -> item(key = r.task.id) { TaskCard(r, vm, onOpenRevision, onStartExam, onStartReview) } }
            }
            if (u.allDone) item { DoneCard() }
            item { Spacer(Modifier.height(24.dp)) }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter))
    }
    sheet?.let { WeeklySheet(it, vm) }
}

// ---------------- status bar ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusBar(u: WeeklyUi, onPrompts: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceContainerLow, border = BorderStroke(1.dp, cs.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(Week.dayName(u.day), style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
                    Text(Bn.show(Bn.date(u.date)), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                BadgedBox(badge = { if (u.promptsOpen > 0) Badge { Text(Bn.num(u.promptsOpen)) } }) {
                    IconButton(onClick = onPrompts) { Icon(Icons.Filled.Notifications, contentDescription = "আজকের ৫টি ভুল প্রশ্ন", tint = cs.primary) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(Bn.show(Week.phaseLabel(u.day)), cs.primaryContainer, cs.onPrimaryContainer)
                u.examDaysLeft?.takeIf { it >= 0 }?.let { Chip("পরীক্ষা ${Bn.num(it)} দিন বাকি", cs.secondaryContainer, cs.onSecondaryContainer) }
            }
            if (u.total > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { if (u.total == 0) 0f else u.done.toFloat() / u.total },
                        modifier = Modifier.weight(1f).height(6.dp), color = cs.primary, trackColor = cs.surfaceContainerHighest,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("${Bn.num(u.done)}/${Bn.num(u.total)}", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val k = u.counters
                Stat("শব্দ", k.vocab); Stat("Idioms", k.idioms); Stat("Prep", k.prepositions); Stat("One-word", k.ows)
                Stat("বাংলা বিরচন", k.bangla); Stat("অধ্যায়", k.chapters); Stat("স্ট্রিক", k.streak)
            }
        }
    }
}

@Composable
private fun Stat(label: String, n: Int) {
    val cs = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(12.dp), color = cs.surfaceContainerLowest, border = BorderStroke(1.dp, cs.outlineVariant)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Bn.num(n), style = MaterialTheme.typography.titleMedium, color = cs.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun Chip(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
private fun SectionTitle(title: String, sub: String?) {
    Column(Modifier.padding(top = 6.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        sub?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

// ---------------- banners & phase card ----------------

@Composable
private fun BacklogBanner(u: WeeklyUi, vm: WeeklyTodayViewModel, onStartExam: (Long) -> Unit, onOpenRevision: (Long) -> Unit, onStartReview: (Long) -> Unit) {
    val c = BcsTheme.colors
    Surface(shape = RoundedCornerShape(20.dp), color = c.orange.copy(alpha = 0.10f), border = BorderStroke(1.5.dp, c.orange.copy(alpha = 0.55f))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("অসমাপ্ত কাজ: ${Bn.num(u.backlog.size)}টি", style = MaterialTheme.typography.titleMedium, color = c.orange)
            Text("আগে এগুলো শেষ করুন — তারপর আজকের নতুন কাজ খুলবে।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            u.backlog.forEach { r -> TaskCard(r, vm, onOpenRevision, onStartExam, onStartReview, late = true) }
        }
    }
}

@Composable
private fun PhaseCard(u: WeeklyUi, vm: WeeklyTodayViewModel, onOpenRevision: (Long) -> Unit, onStartExam: (Long) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val hero = u.hero
    Surface(shape = RoundedCornerShape(20.dp), color = cs.primaryContainer.copy(alpha = 0.55f)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                hero?.task?.type == WType.EXAM -> {
                    Text("মুখস্থ পরীক্ষা মোড", style = MaterialTheme.typography.titleLarge, color = cs.onPrimaryContainer)
                    Text("এই সপ্তাহে যা মুখস্থ করেছেন — প্রতিটির জন্য একটি MCQ (বিসিএস, পেট্রোবাংলা, বিসিআইসি-র প্রশ্নের ধরনে) · প্রতি ভুলে −০.৫",
                        style = MaterialTheme.typography.bodyMedium, color = cs.onPrimaryContainer)
                    if (hero.done) Text("✓ পরীক্ষা দেওয়া হয়েছে", color = BcsTheme.colors.success, style = MaterialTheme.typography.titleSmall)
                    else if (u.examOpen && !hero.locked) Button(onClick = { onStartExam(hero.task.id) }) { Text("পরীক্ষা শুরু করুন") }
                    else Text(if (hero.locked) "আগে অসমাপ্ত কাজ শেষ করুন" else "শুক্রবার সন্ধ্যা ৬টা থেকে খুলবে · শনিবারের কাজের আগে দিতে হবে",
                        style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                }
                hero?.task?.type == WType.REVISION -> {
                    Text("বৃহস্পতিবার রিভিশন হাব", style = MaterialTheme.typography.titleLarge, color = cs.onPrimaryContainer)
                    Text("শনিবার থেকে যা মুখস্থ ও নিজে লিখেছেন — বিষয় ও টপিক ধরে সাজানো, সাথে মিলিয়ে MCQ।", style = MaterialTheme.typography.bodyMedium, color = cs.onPrimaryContainer)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onOpenRevision(u.weekStart) }, enabled = !hero.locked) { Text("রিভিশন হাব খুলুন") }
                        if (!hero.done) OutlinedButton(onClick = { vm.toggle(hero) }) { Text("রিভিশন শেষ") }
                        else Text("✓ শেষ", color = BcsTheme.colors.success, modifier = Modifier.align(Alignment.CenterVertically))
                    }
                }
                u.phase == Phase.FRIDAY -> {
                    Text("শুক্রবার", style = MaterialTheme.typography.titleLarge, color = cs.onPrimaryContainer)
                    Text("দিনে অসমাপ্ত কাজ শেষ করুন; সন্ধ্যা থেকে সাপ্তাহিক মুখস্থ পরীক্ষা।", style = MaterialTheme.typography.bodyMedium, color = cs.onPrimaryContainer)
                }
                else -> {
                    Text("স্ট্যাকিং দিন", style = MaterialTheme.typography.titleLarge, color = cs.onPrimaryContainer)
                    Text("প্রতিদিনের নতুন অংশ আগের দিনগুলোর সাথে বুধবার পর্যন্ত জমা হয় — বৃহস্পতিবার রিভিশন, শুক্রবার রাতে পরীক্ষা।",
                        style = MaterialTheme.typography.bodyMedium, color = cs.onPrimaryContainer)
                    TextButton(onClick = { onOpenRevision(u.weekStart) }, contentPadding = PaddingValues(0.dp)) { Text("এই সপ্তাহের সব মুখস্থ দেখুন") }
                }
            }
        }
    }
}

@Composable
private fun StartCard(onToday: () -> Unit, onSaturday: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceContainerLowest, border = BorderStroke(1.dp, cs.outlineVariant)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("সাপ্তাহিক রুটিন", style = MaterialTheme.typography.titleLarge)
            Text("শনি–বুধ: প্রতিদিন ৫টি শব্দ, ২০টি Idiom, ১০টি Preposition, ১০টি One-word ও ৩টি বাংলা বিরচন টপিক — বুধবার পর্যন্ত জমা হয়। " +
                "বৃহস্পতিবার রিভিশন, শুক্রবার রাতে শুধু মুখস্থ অংশের পরীক্ষা। সাথে সকাল/রাতের পড়া।", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onToday) { Text("আজ থেকে শুরু") }
                OutlinedButton(onClick = onSaturday) { Text("শনিবার থেকে") }
            }
        }
    }
}

@Composable
private fun DoneCard() {
    val c = BcsTheme.colors
    Surface(shape = RoundedCornerShape(20.dp), color = c.success.copy(alpha = 0.10f)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, null, tint = c.success)
            Spacer(Modifier.width(10.dp))
            Text("আজকের সব কাজ শেষ। দারুণ!", style = MaterialTheme.typography.titleMedium, color = c.success)
        }
    }
}

// ---------------- task card ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskCard(
    r: WRow, vm: WeeklyTodayViewModel, onOpenRevision: (Long) -> Unit, onStartExam: (Long) -> Unit, onStartReview: (Long) -> Unit,
    late: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    val t = r.task
    val open = { when (t.type) {
        WType.INPUT -> vm.openInput(t)
        WType.VOCAB, WType.IDIOM -> vm.openStack(t)
        WType.REVISION -> onOpenRevision(t.ref.toLongOrNull() ?: Week.start(t.createdDay))
        WType.EXAM -> onStartExam(t.id)
        WType.READ -> vm.toggle(r)
        else -> if (t.type == com.maruf.bcsprostuti.plan.TaskType.REVIEW) onStartReview(t.id) else vm.toggle(r)
    } }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (r.done) cs.surfaceContainer else cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (late) BcsTheme.colors.orange.copy(alpha = 0.5f) else cs.outlineVariant),
        modifier = Modifier.fillMaxWidth().alpha(if (r.locked) 0.55f else 1f).clickable(enabled = !r.locked) { open() },
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            CheckDot(r) { vm.toggle(r) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(Bn.show(t.title), style = MaterialTheme.typography.titleSmall, color = if (r.done) cs.onSurfaceVariant else cs.onSurface)
                if (t.subtitle.isNotBlank()) Text(Bn.show(t.subtitle), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (late) Tag("${Bn.num(r.age)} দিন আগের", BcsTheme.colors.orange)
                    if (t.type == WType.INPUT) Tag("লেখা ${Bn.num(r.entries)}/${Bn.num(r.target)}", if (r.entries >= r.target) BcsTheme.colors.success else cs.primary)
                    if (t.type == WType.VOCAB || t.type == WType.IDIOM) Tag("আজ ${Bn.num(r.target)}টি + আগের দিনের স্ট্যাক", cs.primary)
                    if (r.locked) Tag("অসমাপ্ত শেষ হলে খুলবে", cs.outline)
                }
                if (!r.locked) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    when (t.type) {
                        WType.INPUT -> SmallAction("লিখুন") { vm.openInput(t) }
                        WType.VOCAB, WType.IDIOM -> SmallAction("স্ট্যাক") { vm.openStack(t) }
                        else -> {}
                    }
                    if (t.type in setOf(WType.VOCAB, WType.IDIOM, WType.INPUT, WType.READ, WType.REVISION)) SmallAction("প্রশ্ন") { vm.openQuestions(t) }
                }
            }
            if (r.locked) Icon(Icons.Filled.Lock, contentDescription = null, tint = cs.outline, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun CheckDot(r: WRow, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val c = BcsTheme.colors
    Surface(
        shape = CircleShape, color = if (r.done) c.success else Color.Transparent,
        border = BorderStroke(2.dp, if (r.done) c.success else cs.outline), modifier = Modifier.size(26.dp).clickable(onClick = onClick),
    ) {
        if (r.done) Box(contentAlignment = Alignment.Center) { Text("✓", color = cs.surface, style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable
private fun Tag(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.10f)) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Composable
internal fun SmallAction(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp), modifier = Modifier.height(32.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

