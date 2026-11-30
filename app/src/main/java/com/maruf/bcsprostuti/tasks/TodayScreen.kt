package com.maruf.bcsprostuti.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.plan.LoadSuggestion
import com.maruf.bcsprostuti.ui.components.EmptyState
import com.maruf.bcsprostuti.ui.components.LotusDivider
import com.maruf.bcsprostuti.ui.components.ProgressRing
import com.maruf.bcsprostuti.ui.components.ScreenHeader
import com.maruf.bcsprostuti.ui.components.StitchCard
import com.maruf.bcsprostuti.ui.theme.BcsTheme

@Composable
fun TodayScreen(
    vm: TodayViewModel,
    onOpenTask: (Long) -> Unit,
    setupCard: @Composable () -> Unit,
) {
    val state by vm.ui.collectAsStateWithLifecycle()
    val ui = state
    if (ui == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item {
            ScreenHeader(
                title = "আজ",
                subtitle = Bn.dateWithDay(ui.date),
                trailing = { ui.examDaysLeft?.let { ExamCountdown(it) } },
            )
        }
        ui.routineLabel?.let { label ->
            item {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(start = 66.dp, end = 16.dp, bottom = 4.dp),
                )
            }
        }
        if (ui.routineWaiting) item { StartRoutineCard(onToday = { vm.startRoutine(0) }, onTomorrow = { vm.startRoutine(1) }) }
        item { SummaryCard(ui) }
        item { setupCard() }
        if (ui.catchUpActive) item { InfoBanner("আজ ক্যাচ-আপ দিন: নতুন ঐচ্ছিক কাজ বন্ধ। বকেয়া শেষ করুন।") }
        if (ui.showCatchUpBanner) item { CatchUpBanner(ui.overdueOpen, vm::startCatchUp) }
        ui.loadSuggestion?.let { s -> item { LoadBanner(s, onAccept = { vm.acceptLoad(s) }, onDismiss = vm::dismissLoad) } }
        ui.closeOut?.let { co -> item { CloseOutCard(co, onPick = vm::pinForTomorrow) } }

        if (ui.isEmpty && !ui.routineWaiting) {
            item { EmptyState("আজ কোনো কাজ নেই", "কনটেন্ট যোগ হলে এখানে প্রতিদিনের তালিকা দেখা যাবে।") }
        }
        section("আগে করুন", ui.pinned, ui, vm, onOpenTask, accent = true)
        section("বকেয়া", ui.overdue, ui, vm, onOpenTask)
        section("আবশ্যিক", ui.mandatory, ui, vm, onOpenTask)
        section("অন্যান্য", ui.others, ui, vm, onOpenTask)
        if (!ui.isEmpty) item { LotusDivider(Modifier.padding(horizontal = 40.dp, vertical = 16.dp)) }
    }
}

private fun LazyListScope.section(
    title: String,
    rows: List<TaskRow>,
    ui: TodayUi,
    vm: TodayViewModel,
    onOpenTask: (Long) -> Unit,
    accent: Boolean = false,
) {
    if (rows.isEmpty()) return
    item(key = "h-$title") {
        val left = rows.count { !it.done }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = if (accent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (left == 0) "সব শেষ" else "${Bn.count(left)} বাকি",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    items(rows, key = { "t-${it.task.id}" }) { row ->
        TaskRowItem(
            row = row,
            redDays = ui.redDays,
            onToggle = { vm.toggle(row.task.id, !row.done) },
            onOpen = { onOpenTask(row.task.id) },
        )
    }
}

@Composable
private fun SummaryCard(ui: TodayUi) {
    StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                done = ui.done,
                total = ui.total,
                color = if (ui.complete) BcsTheme.colors.success else MaterialTheme.colorScheme.primary,
            )
            Column(
                Modifier
                    .padding(start = 18.dp)
                    .weight(1f),
            ) {
                Text(
                    "আজ ${Bn.num(ui.total)}টির মধ্যে ${Bn.num(ui.done)}টি শেষ",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "আবশ্যিক: ${Bn.num(ui.mandatoryDone)}/${Bn.num(ui.mandatoryTotal)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(6.dp))
                if (ui.complete) {
                    StatusPill("সম্পূর্ণ ✓", BcsTheme.colors.success)
                } else {
                    val (c, n) = ui.consistency
                    if (n > 0) {
                        Text(
                            "শেষ ${Bn.num(n)} দিনের মধ্যে ${Bn.num(c)} দিন সম্পূর্ণ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (ui.streak > 0) {
                    Text(
                        "ধারা: ${Bn.num(ui.streak)} দিন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamCountdown(daysLeft: Long) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (daysLeft >= 0) Bn.num(daysLeft) else "—",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text("দিন বাকি", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
    }
}

@Composable
fun StatusPill(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.15f)) {
        Text(
            text,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun ageColor(age: Int, redDays: Int): Color = when {
    age >= redDays -> BcsTheme.colors.red
    age == redDays - 1 && age >= 2 -> BcsTheme.colors.orange
    age >= 2 -> BcsTheme.colors.orange
    else -> BcsTheme.colors.amber
}

@Composable
private fun TaskRowItem(row: TaskRow, redDays: Int, onToggle: () -> Unit, onOpen: () -> Unit) {
    val t = row.task
    val faded = if (row.done) 0.55f else 1f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onOpen, role = Role.Button)
            .padding(start = 12.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = row.done,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = BcsTheme.colors.success),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = 4.dp),
        ) {
            Text(
                Bn.show(t.title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = faded),
                textDecoration = if (row.done) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (t.subtitle.isNotBlank()) {
                Text(
                    Bn.show(t.subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = faded),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (row.subsTotal > 0) {
                Text(
                    "ধাপ ${Bn.num(row.subsDone)}/${Bn.num(row.subsTotal)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = faded),
                )
            }
        }
        if (row.age > 0 && !row.done) {
            val color = ageColor(row.age, redDays)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .background(color, CircleShape),
                )
                Spacer(Modifier.width(4.dp))
                Text("${Bn.num(row.age)} দিন", style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
    }
}

@Composable
private fun StartRoutineCard(onToday: () -> Unit, onTomorrow: () -> Unit) {
    StitchCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        container = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text("প্রতিদিনের রুটিন", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(
            Bn.show("যেদিন শুরু করবেন সেদিনই Day ১, তারপর থেকে রুটিন চলতেই থাকবে। প্রতিদিন মূল পড়া, গণিত/মানসিক, বাংলা বিরচন, ৫টি শব্দ আর Extra; শুক্রবার রাতে সাপ্তাহিক পরীক্ষা।"),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onTomorrow) { Text("কাল থেকে") }
            Button(onClick = onToday) { Text("আজ থেকে শুরু") }
        }
    }
}

@Composable
private fun InfoBanner(text: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun CatchUpBanner(overdue: Int, onStart: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                "বকেয়া ${Bn.count(overdue)} জমে গেছে",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                "আজ একটা ক্যাচ-আপ দিন করবেন? আজকের নতুন ঐচ্ছিক অধ্যায়গুলো কাল আসবে, আজ শুধু বকেয়া আর আবশ্যিক।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = onStart) { Text("আজ ক্যাচ-আপ দিন") }
            }
        }
    }
}

@Composable
private fun LoadBanner(s: LoadSuggestion, onAccept: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                "কয়েক দিন ধরে কাজ বাকি থেকে যাচ্ছে",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                "চাপ একটু কমাবেন? প্রতিদিনের বিষয় ${Bn.num(s.fromSubjects)} → ${Bn.num(s.toSubjects)}, " +
                    "মুখস্থ আইটেম ${Bn.num(s.fromItems)} → ${Bn.num(s.toItems)}। পরে সেটিংস থেকে বদলানো যাবে।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("এখন না") }
                Button(onClick = onAccept) { Text("কমান") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloseOutCard(co: CloseOutUi, onPick: (Long?) -> Unit) {
    var choice by remember { mutableStateOf<Long?>(null) }
    StitchCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        container = MaterialTheme.colorScheme.surfaceContainerLow,
        stitch = BcsTheme.colors.ornamentAccent.copy(alpha = 0.6f),
    ) {
        Text("দিনের হিসাব", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.size(4.dp))
        Text("শেষ হয়েছে: ${Bn.count(co.doneTitles.size)}", style = MaterialTheme.typography.bodyMedium)
        if (co.moving.isEmpty()) {
            Text(
                "সব কাজ শেষ — দারুণ দিন!",
                style = MaterialTheme.typography.bodyMedium,
                color = BcsTheme.colors.success,
                fontWeight = FontWeight.SemiBold,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onPick(null) }) { Text("ঠিক আছে") }
            }
            return@StitchCard
        }
        Text(
            "কালকে যাবে: ${Bn.count(co.moving.size)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.size(10.dp))
        Text("কাল কোনটা আগে করবেন?", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            co.moving.take(8).forEach { r ->
                FilterChip(
                    selected = choice == r.task.id,
                    onClick = { choice = r.task.id },
                    label = { Text(Bn.show(r.task.title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { onPick(null) }) { Text("এড়িয়ে যান") }
            Button(onClick = { onPick(choice) }, enabled = choice != null) { Text("পিন করুন") }
        }
    }
}

@Composable
fun SmallChip(text: String) {
    AssistChip(onClick = {}, label = { Text(text, style = MaterialTheme.typography.labelSmall) })
}
