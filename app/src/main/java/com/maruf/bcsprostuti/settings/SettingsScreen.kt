package com.maruf.bcsprostuti.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maruf.bcsprostuti.BuildConfig
import com.maruf.bcsprostuti.core.Bn
import com.maruf.bcsprostuti.ui.components.LotusDivider
import com.maruf.bcsprostuti.ui.components.ScreenHeader
import com.maruf.bcsprostuti.ui.components.StitchCard
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: SettingsViewModel, onShowWhatsNew: () -> Unit) {
    val k by vm.knobs.collectAsStateWithLifecycle()
    val cfg by vm.config.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.message.value = null }
    }

    var timeEdit by remember { mutableStateOf<Pair<String, LocalTime>?>(null) }
    var dateEdit by remember { mutableStateOf(false) }
    var routineDateEdit by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf<android.net.Uri?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::importFile) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(vm::exportBackup) }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { confirmRestore = it }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 40.dp),
        ) {
            ScreenHeader("সেটিংস")

            Section("পরীক্ষা") {
                Row2(
                    "পরীক্ষার তারিখ",
                    k.exam()?.let { Bn.date(it) } ?: "ঠিক করা হয়নি",
                ) { dateEdit = true }
            }

            Section("রুটিন") {
                SwitchRow("Batch Precision রুটিন (১৬ সপ্তাহ, ১১২ দিন)", k.routineId.isNotBlank()) { v ->
                    vm.update { it.copy(routineId = if (v) "batch-precision-v4" else "", routineStart = it.routineStart ?: LocalDate.now().plusDays(1).toString()) }
                }
                if (k.routineId.isNotBlank()) {
                    Row2("Day ১ শুরুর তারিখ", k.routineStartDay()?.let { Bn.date(LocalDate.ofEpochDay(it)) } ?: "এখনো শুরু হয়নি") { routineDateEdit = true }
                }
                Text(
                    "রুটিন চালু থাকলে প্রতিদিনের তালিকা রুটিন থেকে আসে; প্রতিটি অংশ টিক দিলে তবেই পরের দিনেরটা আসে। রুটিন বন্ধ করলে সাধারণ ঘূর্ণন (মুখস্থ টপিক, গ্রামার, অধ্যায়) চলবে।",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SwitchRow("সাপ্তাহিক পরীক্ষা (শুক্রবার)", k.weeklyExam) { v -> vm.update { it.copy(weeklyExam = v) } }
                if (k.weeklyExam) Stepper("সাপ্তাহিক পরীক্ষায় প্রশ্ন", k.weeklyExamQuestions, 10..100) { v -> vm.update { it.copy(weeklyExamQuestions = v) } }
                Stepper("প্রতিদিন ভুল প্রশ্ন রিভিশন (সর্বোচ্চ)", k.mistakeReviewPerDay, 0..50) { v -> vm.update { it.copy(mistakeReviewPerDay = v) } }
            }

            Section("নোটিফিকেশন") {
                Row2("সকালের রিমাইন্ডার", Bn.time(k.morning)) { timeEdit = "morning" to k.morning }
                SwitchRow("বিকেলের রিমাইন্ডার (কিছু বাকি থাকলে)", k.afternoonNudge) { v -> vm.update { it.copy(afternoonNudge = v) } }
                if (k.afternoonNudge) Row2("বিকেলের সময়", Bn.time(k.afternoon)) { timeEdit = "afternoon" to k.afternoon }
                Row2("সন্ধ্যার সতর্কতা ও দিনের হিসাব", Bn.time(k.evening)) { timeEdit = "evening" to k.evening }
                Row2(
                    "নিরব সময় (২৪ MCQ — ফেজ ৪)",
                    "${Bn.time(Knobs.time(k.quietStart, LocalTime.MIDNIGHT))} – ${Bn.time(Knobs.time(k.quietEnd, LocalTime.of(6, 0)))}",
                ) { timeEdit = "quietStart" to Knobs.time(k.quietStart, LocalTime.MIDNIGHT) }
            }

            Section("রুটিন") {
                Stepper("প্রতিদিন নতুন শব্দ", k.vocabPerDay, 1..15) { v -> vm.update { it.copy(vocabPerDay = v) } }
                Stepper("প্রতিদিন মুখস্থ টপিক", k.memoTopicsPerDay, 1..cfg.memoTopics.size.coerceAtLeast(1)) { v -> vm.update { it.copy(memoTopicsPerDay = v) } }
                Stepper("প্রতি মুখস্থ টাস্কে আইটেম", k.memoItemsPerTask, 5..10) { v -> vm.update { it.copy(memoItemsPerTask = v) } }
                Stepper("পরীক্ষায় প্রশ্ন সংখ্যা", k.examQuestions, 5..50) { v -> vm.update { it.copy(examQuestions = v) } }
                val flexN = cfg.flexibleSubjects.size
                Stepper(
                    "প্রতিদিন কয়টি বিষয় (বাংলাদেশ বাদে)",
                    if (k.subjectsPerDay <= 0) flexN else k.subjectsPerDay,
                    1..flexN.coerceAtLeast(1),
                    format = { if (it >= flexN) "সব (${Bn.num(it)})" else Bn.num(it) },
                ) { v -> vm.update { it.copy(subjectsPerDay = if (v >= flexN) 0 else v) } }
                Stepper("বকেয়া কত হলে ক্যাচ-আপ পরামর্শ", k.backlogThreshold, 3..30) { v -> vm.update { it.copy(backlogThreshold = v) } }
                Stepper("বড় অধ্যায় ভাগ: যত পৃষ্ঠার বেশি", k.splitPagesOver, 5..100) { v -> vm.update { it.copy(splitPagesOver = v) } }
                Stepper("প্রতি ভাগে পৃষ্ঠা", k.chunkPages, 3..50) { v -> vm.update { it.copy(chunkPages = v) } }
                Text(
                    "নতুন সংখ্যাগুলো আগামীকালের তালিকা থেকে কাজ করবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Section("থিম") {
                val options = listOf("system" to "সিস্টেম", "light" to "আলো", "dark" to "অন্ধকার")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    options.forEachIndexed { i, (id, label) ->
                        SegmentedButton(
                            selected = k.theme == id,
                            onClick = { vm.update { it.copy(theme = id) } },
                            shape = SegmentedButtonDefaults.itemShape(i, options.size),
                        ) { Text(label) }
                    }
                }
            }

            Section("ফিচার") {
                cfg.features.forEach { f ->
                    SwitchRow(
                        "${f.name}" + if (!f.built) " (ফেজ ${Bn.num(f.phase)} — এখনো তৈরি হয়নি)" else "",
                        k.feature(f.id) && f.built,
                        enabled = f.built,
                    ) { v -> vm.update { it.copy(features = it.features + (f.id to v)) } }
                }
            }

            Section("কনটেন্ট") {
                Text(
                    "অধ্যায় ${Bn.num(counts["chapter"] ?: 0)} · মুখস্থ আইটেম ${Bn.num(counts["memo"] ?: 0)} (নমুনা ${Bn.num(counts["memoSample"] ?: 0)})\n" +
                        "শব্দ ${Bn.num(counts["vocab"] ?: 0)} (নমুনা ${Bn.num(counts["vocabSample"] ?: 0)}) · প্রশ্ন ${Bn.num(counts["question"] ?: 0)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.padding(top = 8.dp)) {
                    Text("ফাইল থেকে ইমপোর্ট (JSON / শব্দের CSV)")
                }
            }

            Section("ব্যাকআপ") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { exportLauncher.launch("bcs-backup-${LocalDate.now()}.json") }) { Text("ব্যাকআপ নিন") }
                    OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) }) { Text("রিস্টোর") }
                }
                Text(
                    "ব্যাকআপে সব অগ্রগতি, সেটিংস ও কনটেন্ট থাকে। Downloads ফোল্ডারে রাখুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Box(Modifier.padding(horizontal = 16.dp)) { SetupChecklist(compact = false) }

            Section("অ্যাপ") {
                Row2("সংস্করণ", Bn.digits(BuildConfig.VERSION_NAME)) { onShowWhatsNew() }
                Row2("সব সেটিংস ডিফল্টে ফেরান", "") { vm.resetDefaults() }
                Row2("অগ্রগতি রিসেট (দিন, টাস্ক, স্কোর)", "") { confirmReset = true }
            }
            LotusDivider(Modifier.padding(horizontal = 40.dp, vertical = 12.dp))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    timeEdit?.let { (key, initial) ->
        androidx.compose.runtime.key(key) { TimeDialog(initial, onDismiss = { timeEdit = null }) { t ->
            val s = Knobs.fmt(t)
            vm.update {
                when (key) {
                    "morning" -> it.copy(morningTime = s)
                    "afternoon" -> it.copy(afternoonTime = s)
                    "evening" -> it.copy(eveningTime = s)
                    "quietStart" -> it.copy(quietStart = s)
                    else -> it
                }
            }
            timeEdit = if (key == "quietStart") "quietEnd" to Knobs.time(k.quietEnd, LocalTime.of(6, 0)) else null
            if (key == "quietEnd") vm.update { it.copy(quietEnd = s) }
        } }
    }

    if (dateEdit) {
        val initial = k.exam()?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { dateEdit = false },
            confirmButton = {
                TextButton(onClick = {
                    val ms = state.selectedDateMillis
                    val d = ms?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    vm.update { it.copy(examDate = d?.toString()) }
                    dateEdit = false
                }) { Text("ঠিক আছে") }
            },
            dismissButton = { TextButton(onClick = { dateEdit = false }) { Text("বাতিল") } },
        ) { DatePicker(state) }
    }

    if (routineDateEdit) {
        val initial = k.routineStartDay()?.let { LocalDate.ofEpochDay(it) }?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { routineDateEdit = false },
            confirmButton = {
                TextButton(onClick = {
                    val d = state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    if (d != null) vm.update { it.copy(routineStart = d.toString()) }
                    routineDateEdit = false
                }) { Text("রুটিন এই তারিখ থেকে") }
            },
            dismissButton = { TextButton(onClick = { routineDateEdit = false }) { Text("বাতিল") } },
        ) {
            Column {
                Text(
                    "তারিখ বদলালে রুটিন আবার Day ১ থেকে শুরু হবে (আজকের টিক দেওয়া কাজ থাকবে)।",
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
                DatePicker(state)
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("অগ্রগতি রিসেট করবেন?") },
            text = { Text("সব দিনের হিসাব, টাস্ক, রুটিনের অবস্থান ও পরীক্ষার স্কোর মুছে যাবে। প্রশ্নব্যাংক, ভুল প্রশ্ন, উক্তি ও সেটিংস থাকবে। রুটিন আবার Day ১ থেকে শুরু করতে হবে।") },
            confirmButton = { TextButton(onClick = { vm.resetProgress(); confirmReset = false }) { Text("রিসেট") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("বাতিল") } },
        )
    }

    confirmRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { confirmRestore = null },
            title = { Text("রিস্টোর করবেন?") },
            text = { Text("এখনকার সব অগ্রগতি মুছে ব্যাকআপ ফাইলের ডেটা বসবে। আগে একটা ব্যাকআপ নিয়ে রাখা ভালো।") },
            confirmButton = { TextButton(onClick = { vm.restoreBackup(uri); confirmRestore = null }) { Text("রিস্টোর") } },
            dismissButton = { TextButton(onClick = { confirmRestore = null }) { Text("বাতিল") } },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    StitchCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun Row2(title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun Stepper(title: String, value: Int, range: IntRange, format: (Int) -> String = { Bn.num(it) }, onChange: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = { onChange((value - 1).coerceIn(range)) }, enabled = value > range.first) { Text("−") }
        Text(
            format(value),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .width(64.dp)
                .padding(horizontal = 4.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        FilledTonalIconButton(onClick = { onChange((value + 1).coerceIn(range)) }, enabled = value < range.last) { Text("+") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initial: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onPick(LocalTime.of(state.hour, state.minute)) }) { Text("ঠিক আছে") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
        text = { TimePicker(state) },
    )
}
